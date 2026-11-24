# 11/24（火）午後 座学資料：JdbcTemplate と `@Sql`

演習に入る前に読む資料です。午後の課題は次の2つです。

- Repository を `NamedParameterJdbcTemplate` で実装し、`@Transactional` で、申請の更新と履歴の追加を1つのトランザクションにまとめる。
- テストで `@Sql` でデータを入れ、テストごとにロールバックされることを確かめる。

この日の完了条件も2つです。

- 途中で例外が起きたとき、申請も履歴も更新されていないことを SQL で確認できる。
- 検査例外（checked 例外）では、既定でロールバックされるかをリファレンスで確かめ、実測でも確認する。

この資料では、次のことを扱います。

- `JdbcTemplate`：`query`・`queryForObject`・`update`、`RowMapper`、例外
- `NamedParameterJdbcTemplate`：名前付きパラメータ、`IN` 句にリストを渡す、ログに出る SQL
- `@Transactional` で2つのテーブルの更新をまとめる。途中で失敗したとき、検査例外のとき
- トランザクションの伝播：REQUIRED と REQUIRES_NEW
- テストの `@Transactional` と `@Sql`：テストごとのロールバックと、その落とし穴

ロールバックの規則とプロキシの仕組みは、[11/16 午後の資料](11-16_午後_座学資料_Transactional.md)で扱いました。ここでは、2つのテーブルを使って確かめ直すだけにします。例は、午前と同じく、演習の答えにならないよう、同じ形の別の題材（審査予定と、その状態の履歴）にしました。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 準備：例の構成 | 5分 |
| 1 | `JdbcTemplate` | 8分 |
| 2 | `NamedParameterJdbcTemplate` | 8分 |
| 3 | `@Transactional` で2つのテーブルをまとめる | 7分 |
| 4 | 伝播：REQUIRED と REQUIRES_NEW | 8分 |
| 5 | テストの `@Transactional` と `@Sql` | 9分 |

- 1〜5節には確認問題があります。解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Spring Framework 5.3.x のリファレンス、または PostgreSQL 14 のドキュメント
  - `[ソース：… Lx-y]`：Spring Framework v5.3.20、または PostgreSQL JDBC ドライバ 42.7.14 のソースの該当行
  - `[実測：verify/11-24/jdbc-template テストクラス名 [番号]]`：`mvn test` で確かめた結果。テストは、`[3-2]` のような番号を付けて結果を出力しています。`log/mvn-test.log` でその番号を探すと、直前に、実行された SQL とトランザクションのログが並んでいます

---

## 0. 準備：例の構成

例は、Boot を使わない Spring 5.3.20 の構成です。`verify/11-24/jdbc-template` の `TestConfig` で、次の Bean を作っています。

| Bean | 役割 |
|---|---|
| `DriverManagerDataSource` | `study-postgres` に接続する（11/22 の資料と同じく、ホストの 55432。パスワードは環境変数 `STUDY_PG_PASSWORD`） |
| `DataSourceInitializer` | コンテキストの起動時に `schema.sql` を流し、テーブルを作り直す |
| `JdbcTemplate`・`NamedParameterJdbcTemplate` | SQL を実行する |
| `DataSourceTransactionManager` | `@Transactional` のトランザクションを管理する（11/16 と同じ） |

- 接続の URL には `?currentSchema=verify_1124_jdbc` を付けています。PostgreSQL の JDBC ドライバの `currentSchema` は、接続の search_path に設定するスキーマを指定します [ソース：pgjdbc REL42.7.14 PGProperty.java L231-234](https://github.com/pgjdbc/pgjdbc/blob/REL42.7.14/pgjdbc/src/main/java/org/postgresql/PGProperty.java#L231-L234)。午前の資料で使ったスキーマ `verify_1124` とは分けています。
- テーブル（`schema.sql`）は次の3つです。

| テーブル | 列 |
|---|---|
| `review_schedule`（審査予定） | `id`、`reviewer`、`review_date`、`status` |
| `review_schedule_event`（状態の履歴） | `id`（serial）、`schedule_id`（`review_schedule` への外部キー）、`status`、`note varchar(20)` |
| `review_operation_log`（操作の記録。4節で使う） | `id`（serial）、`schedule_id`、`operation` |

- `note` を `varchar(20)` にしているのは、21文字の `note` を渡して、履歴の INSERT をわざと失敗させるためです。テストのデータ（`data.sql`）は、201（Sato、SCHEDULED）、202（Sato、DONE）、203（Suzuki、SCHEDULED）の3行です。

---

## 1. `JdbcTemplate`

### 構文とルール

- `JdbcTemplate` は、接続の取得と解放、文の作成と実行を受け持ちます。アプリケーションのコードは、SQL を渡して結果を取り出すだけです。JDBC の例外は、`org.springframework.dao` の例外の階層に変換されます [一次情報：Data Access 3.3.1 Using JdbcTemplate](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-JdbcTemplate)。この階層の根は `DataAccessException` です [一次情報：Data Access 2.1 Consistent Exception Hierarchy](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#dao-exceptions)。`DataAccessException` は `NestedRuntimeException` のサブクラスで、非検査例外です [ソース：DataAccessException.java L40](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/dao/DataAccessException.java#L40)。
- このクラスが出す SQL は、すべて DEBUG レベルでログに出ます [一次情報：Data Access 3.3.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-JdbcTemplate)。

| メソッド | 用途 |
|---|---|
| `query(sql, rowMapper, args...)` | 複数行を `List` にする |
| `queryForObject(sql, Integer.class, args...)` | 1行1列（件数など） |
| `queryForObject(sql, rowMapper, args...)` | 1行をオブジェクトにする |
| `update(sql, args...)` | INSERT・UPDATE・DELETE。戻り値は、変更した行数 |

[一次情報：Data Access 3.3.1「Querying (SELECT)」「Updating」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-JdbcTemplate-examples-query)

- **`RowMapper`：** `RowMapper` は、`ResultSet` の1行を1つのオブジェクトにします。リファレンスでは、同じラムダを何か所にも書かずに、フィールドに1つ置いて使い回す例を挙げています [一次情報：Data Access 3.3.1「Querying (SELECT)」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-JdbcTemplate-examples-query)。

```java
static final RowMapper<ReviewSchedule> ROW_MAPPER = (rs, rowNum) -> new ReviewSchedule(
        rs.getInt("id"),
        rs.getString("reviewer"),
        rs.getObject("review_date", LocalDate.class),
        rs.getString("status"));
```

- **`queryForObject` の件数：** `queryForObject` は、結果がちょうど1行でないと例外を投げます。0行なら `EmptyResultDataAccessException`、2行以上なら `IncorrectResultSizeDataAccessException` です [ソース：JdbcTemplate.java L885-887](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jdbc/src/main/java/org/springframework/jdbc/core/JdbcTemplate.java#L885-L887)、[ソース：DataAccessUtils.java L93-103](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/dao/support/DataAccessUtils.java#L93-L103)。

### 実測

| 番号 | したこと | 結果 |
|---|---|---|
| 1-1 | `query` と `ROW_MAPPER` で `findById(201)`、`findById(999)` | `Optional[ReviewSchedule[id=201, reviewer=Sato, reviewDate=2026-12-07, status=SCHEDULED]]`、`Optional.empty` |
| 1-2 | `queryForObject` で、0行になる SELECT | `EmptyResultDataAccessException: Incorrect result size: expected 1, actual 0` |
| 1-3 | `queryForObject` で、2行になる SELECT（Sato の予定） | `IncorrectResultSizeDataAccessException: Incorrect result size: expected 1, actual 2` |
| 1-4 | `queryForObject` で、0行に対する `count(*)` | `0`（集計の結果は1行なので、例外にならない） |
| 1-5 | `update` で、201 と 999 の状態を変える | `1`、`0` |

[実測：verify/11-24/jdbc-template JdbcTemplateBasicsTest [1-1]〜[1-5]]

- 「見つからなければ空」にしたいときは、`queryForObject` ではなく、1-1 のように `query` で `List` を受けて、先頭を取ります。主キーで探すので、行は0件か1件です。
- `update` の戻り値が 0 なら、更新する行がなかったということです。例の Service は、0 なら例外を投げています（3節）。

### 確認問題

1. `queryForObject("SELECT name FROM applicant WHERE id = ?", String.class, id)` で、存在しない `id` を渡すと、どうなりますか。
2. `update` の戻り値を見ないで、存在しない `id` を UPDATE しました。何が起きますか。

### 解答

1. `EmptyResultDataAccessException` が投げられます（1-2）。`null` は返りません。
2. 例外にはならず、`update` が 0 を返すだけです（1-5）。戻り値を見ないと、何も更新されていないことに気づけません。

---

## 2. `NamedParameterJdbcTemplate`

### 構文とルール

- `NamedParameterJdbcTemplate` では、`?` の代わりに `:name` の形の名前付きパラメータを書けます。中身の処理は、包んでいる `JdbcTemplate` に任せます [一次情報：Data Access 3.3.2 Using NamedParameterJdbcTemplate](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-NamedParameterJdbcTemplate)。
- 値は、`MapSqlParameterSource`（`Map` を包む）か `Map` で渡します。JavaBean のプロパティを値にする `BeanPropertySqlParameterSource` もあります [一次情報：同](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-NamedParameterJdbcTemplate)。

```java
public int updateStatus(int id, String status) {
    return jdbc.update(
            "UPDATE review_schedule SET status = :status WHERE id = :id",
            new MapSqlParameterSource()
                    .addValue("id", id)
                    .addValue("status", status));
}
```

- **`IN` 句：** JDBC の PreparedStatement では、`?` の数を実行時に変えられません。`NamedParameterJdbcTemplate` は、値に `List`（`Iterable`）を渡すと、要素の数だけ `?` を並べた SQL を組み立てます [一次情報：Data Access 3.8.3 Passing in Lists of Values for IN Clause](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#jdbc-in-clause)、[ソース：NamedParameterUtils.java L287-311](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jdbc/src/main/java/org/springframework/jdbc/core/namedparam/NamedParameterUtils.java#L287-L311)。
- **ログ：** 実行した SQL のログ（`JdbcTemplate` の DEBUG）は、`:name` を `?` に置き換えたあとの SQL です。バインドした値は、`StatementCreatorUtils` の TRACE に出ます [ソース：JdbcTemplate.java L643](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jdbc/src/main/java/org/springframework/jdbc/core/JdbcTemplate.java#L643)、[ソース：StatementCreatorUtils.java L221](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jdbc/src/main/java/org/springframework/jdbc/core/StatementCreatorUtils.java#L221)。

### 実測

`findByIds(List.of(201, 203))`（`WHERE id IN (:ids)`）のログです。

```
[jul] org.springframework.jdbc.core.JdbcTemplate - Executing prepared SQL statement [SELECT id, reviewer, review_date, status FROM review_schedule WHERE id IN (?, ?) ORDER BY id]
```

| 番号 | したこと | 結果 |
|---|---|---|
| 2-1 | `findByIds(List.of(201, 203))` | `IN (?, ?)` に展開され、201 と 203 の2行 |
| 2-2 | `findByIds(List.of())`（空のリスト） | `BadSqlGrammarException`。実行された SQL は `… WHERE id IN () ORDER BY id`、原因は `ERROR: syntax error at or near ")"` |

[実測：verify/11-24/jdbc-template JdbcTemplateBasicsTest [2-1]・[2-2]、log/mvn-test.log]

- ログに出る SQL には、値が入っていません。値は、すぐ後ろの `Setting SQL statement parameter value: column index 1, parameter value [CANCELLED] …` の行で確かめます（ロガー `org.springframework.jdbc.core.StatementCreatorUtils` を TRACE にしたとき。設定は `src/test/resources/logging.properties`）。
- 空のリストは、そのまま渡すと SQL の構文エラーになります。呼ぶ前に、空なら SQL を実行せずに空の結果を返すなどの分岐が必要です。11/27 の検索条件付き一覧でも、同じことが起きます。

### 確認問題

1. `WHERE status IN (:statuses)` に `List.of("DONE", "CANCELLED")` を渡しました。ログには、どんな SQL が出ますか。
2. 画面で条件を1つも選ばなかったので、`:statuses` に空のリストが渡りました。どうなりますか。

### 解答

1. `… WHERE status IN (?, ?)` です（2-1）。`DONE` と `CANCELLED` は、TRACE の行に出ます。
2. `IN ()` になり、`BadSqlGrammarException` になります（2-2）。

---

## 3. `@Transactional` で2つのテーブルをまとめる

### 構文とルール

- 例外とロールバックの既定の規則は、11/16 の資料のとおりです。非検査例外（`RuntimeException` とそのサブクラス）と `Error` ではロールバックされます。検査例外では、既定ではロールバックされません（"Checked exceptions that are thrown from a transactional method do not result in rollback in the default configuration."）。検査例外でもロールバックしたいときは、`rollbackFor` を指定します [一次情報：Data Access 1.4.3 Rolling Back a Declarative Transaction](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-rolling-back)。
- `JdbcTemplate` が投げる `DataAccessException` は非検査例外なので（1節）、SQL の失敗は、既定でロールバックの対象です。

例の Service です。状態の UPDATE と履歴の INSERT を、1つのトランザクションにまとめています。

```java
@Transactional
public void changeStatus(int id, String status, String note) {
    if (schedules.updateStatus(id, status) != 1) {
        throw new IllegalArgumentException("審査予定がありません: " + id);
    }
    events.insert(id, status, note);   // note が21文字以上だと失敗する
}

@Transactional
public void changeStatusAndNotify(int id, String status, String note) throws NotifyException {
    // 上と同じ2つの更新のあと、通知する。NotifyException は検査例外
    notifier.notifyChanged(id, status);
}
```

### 実測

テストには `@Transactional` を付けていません。Service のトランザクションが本当にコミットされたか、ロールバックされたかを、テーブルの中身で確かめるためです（理由は5節）。

| 番号 | したこと | 投げられた例外 | テーブル（審査予定の状態 / 履歴の件数） |
|---|---|---|---|
| 3-1 | 正常に終わる | なし | 201=CANCELLED / event=1 |
| 3-2 | 21文字の `note` で、履歴の INSERT が失敗 | `DataIntegrityViolationException`（原因は `ERROR: value too long for type character varying(20)`） | 201=SCHEDULED / event=0 |
| 3-3 | 2つの更新のあと、通知で検査例外 | `NotifyException` | **201=CANCELLED / event=1** |
| 3-4 | 3-3 と同じ。ただし `@Transactional(rollbackFor = NotifyException.class)` | `NotifyException` | 201=SCHEDULED / event=0 |

[実測：verify/11-24/jdbc-template ServiceRollbackTest [3-1]〜[3-4]]

- 3-2 は、UPDATE が成功したあとで INSERT が失敗しました。それでも、UPDATE も戻っています。ログは、`Initiating transaction rollback` です。
- 3-3 では、例外が呼び出し元に届いたのに、2つの更新はコミットされています。ログは `Initiating transaction commit` です。呼び出し元から見ると「失敗した」のに、データは変わっています。
- 3-2 の `DataIntegrityViolationException` は、PostgreSQL の SQLState `22001`（string_data_right_truncation）を、Spring が変換したものです。Spring は、SQLState の先頭2文字が `22` の例外を `DataIntegrityViolationException` にします [ソース：SQLStateSQLExceptionTranslator.java L70](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jdbc/src/main/java/org/springframework/jdbc/support/SQLStateSQLExceptionTranslator.java#L70)、[一次情報：PostgreSQL 14 Appendix A. PostgreSQL Error Codes](https://www.postgresql.org/docs/14/errcodes-appendix.html)。

スケジュールの完了条件「途中で例外が起きたとき、申請も履歴も更新されていないことを SQL で確認できる」は、3-2 と同じ形で確かめます。psql で確かめるときも、午前の資料5節のとおり、別のセッションから見えるのはコミットされた値だけです。

### 確認問題

1. 申請の更新と履歴の追加をまとめた `@Transactional` メソッドで、履歴の追加のあとにファイルを書き、`IOException` が投げられました。申請と履歴はどうなりますか。
2. 1 で、申請も履歴も戻したいときは、どうしますか。

### 解答

1. 両方ともコミットされます。`IOException` は検査例外なので、既定ではロールバックされません（3-3、Data Access 1.4.3）。
2. `@Transactional(rollbackFor = IOException.class)` にします（3-4）。

---

## 4. 伝播：REQUIRED と REQUIRES_NEW

### 構文とルール

Spring のトランザクションには、物理的なトランザクション（データベースの実際のトランザクション）と、論理的なトランザクション（`@Transactional` のメソッドごとの範囲）があります [一次情報：Data Access 1.4.7 Transaction Propagation](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#tx-propagation)。

| 伝播 | 動き |
|---|---|
| `REQUIRED`（既定） | 外側にトランザクションがあれば、それに参加する。なければ新しく始める。参加したメソッドの範囲がロールバックのみ（rollback-only）の印を付けると、外側のトランザクションもコミットできなくなる |
| `REQUIRES_NEW` | 外側のトランザクションに参加せず、いつも別の物理的なトランザクションを使う。外側とは別にコミット・ロールバックし、外側のロールバックの影響を受けない。新しいデータベース接続を取る |

[一次情報：Data Access 1.4.7「Understanding PROPAGATION_REQUIRED」「Understanding PROPAGATION_REQUIRES_NEW」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#tx-propagation-required)

- **REQUIRED の内側の失敗を catch した場合：** 内側（REQUIRED で参加したメソッド）が例外を投げると、トランザクション全体にロールバックのみの印が付きます。外側がその例外を catch して正常に終わっても、外側はコミットできません。`UnexpectedRollbackException` が投げられます。リファレンスは、これを「呼び出し元が、コミットされていないのにコミットされたと思い込まないため」の想定どおりの動きとしています [一次情報：Data Access 1.4.7「Understanding PROPAGATION_REQUIRED」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#tx-propagation-required)。
- **REQUIRES_NEW と接続の数：** 外側の接続を持ったまま、内側が新しい接続を取ります。接続プールの大きさが同時に動くスレッドの数を上回っていないと、接続を待ち合ってデッドロックになりえます [一次情報：Data Access 1.4.7「Understanding PROPAGATION_REQUIRES_NEW」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#tx-propagation-requires_new)。

### 実測

**4-1 REQUIRED の内側の例外を catch して続ける（悪い例）**

```java
@Transactional
public void changeStatusIgnoringRuleViolation(int id, String status) {
    try {
        rule.verifyChangeable(id);   // @Transactional（REQUIRED）。DONE なら IllegalStateException
    } catch (IllegalStateException e) {
        // 確認の失敗を無視して続ける
    }
    updateAndAddEvent(id, status, null);
}
```

DONE の 202 で呼ぶと、ログは次の順に出ました（接続の行は省略）。

```
Creating new transaction with name [...ReviewScheduleService.changeStatusIgnoringRuleViolation]: PROPAGATION_REQUIRED,ISOLATION_DEFAULT
Participating in existing transaction
Executing prepared SQL statement [SELECT id, reviewer, review_date, status FROM review_schedule WHERE id = ?]
Participating transaction failed - marking existing transaction as rollback-only
Executing prepared SQL statement [UPDATE review_schedule SET status = ? WHERE id = ?]
Executing prepared SQL statement [INSERT INTO review_schedule_event (schedule_id, status, note) VALUES (?, ?, ?)]
Global transaction is marked as rollback-only but transactional code requested commit
Initiating transaction rollback
```

呼び出し元には `UnexpectedRollbackException: Transaction rolled back because it has been marked as rollback-only` が届き、UPDATE も INSERT も残りませんでした [実測：verify/11-24/jdbc-template PropagationTest [4-1]]。ソースでは、外側がコミットしようとしたときに、ロールバックのみの印を見てロールバックし、この例外を投げています [ソース：AbstractPlatformTransactionManager.java L703-708、L868-872](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/transaction/support/AbstractPlatformTransactionManager.java#L703-L708)。

**4-2 REQUIRES_NEW の記録は、外側がロールバックしても残る**

```java
@Transactional
public void changeStatusWithOperationLog(int id, String status, String note) {
    operationLog.record(id, "CHANGE_STATUS " + status);   // REQUIRES_NEW
    updateAndAddEvent(id, status, note);                  // note が長すぎて失敗させる
}
```

ログは `Suspending current transaction, creating new transaction with name [...OperationLogService.record]` → 記録の INSERT → `Initiating transaction commit` → `Resuming suspended transaction after completion of inner transaction` → 外側の UPDATE・INSERT → `Initiating transaction rollback` の順でした。結果は、審査予定と履歴が元のまま、操作の記録だけが1行残りました [実測：verify/11-24/jdbc-template PropagationTest [4-2]]。

**4-3 4-1 の内側を REQUIRES_NEW にする**

4-1 と同じ形で、確認のメソッドだけを `@Transactional(propagation = Propagation.REQUIRES_NEW)` にしました。ログは `Suspending current transaction, creating new transaction with name [...StatusRule.verifyChangeableInNewTransaction]` → `Initiating transaction rollback`（内側） → `Resuming suspended transaction after completion of inner transaction` → `Initiating transaction commit`（外側）の順でした。呼び出し元に例外は届かず、202 は CANCELLED になり、履歴も1行入りました [実測：verify/11-24/jdbc-template PropagationTest [4-3]]。

- 4-1 は、「確認に失敗しても警告だけ出して続けたい」と思って書くと、はまる形です。失敗を無視してよいのかを、まず仕様として決めます。続けてよいなら、内側を外側のトランザクションに参加させない形（4-3 など）にします。続けてはいけないなら、catch せずに失敗として扱います。
- 4-2 は、「失敗しても記録は残したい」ときの形です。ただし、REQUIRES_NEW は接続をもう1本使います。

### 確認問題

1. Service A（`@Transactional`）が Service B（`@Transactional`、伝播は既定）を呼び、B が投げた `RuntimeException` を A が catch して、正常に return しました。A の呼び出し元には何が届きますか。
2. 1 で B を `REQUIRES_NEW` にすると、A の呼び出し元には何が届きますか。A の変更はどうなりますか。

### 解答

1. `UnexpectedRollbackException` です。B の失敗で、トランザクション全体にロールバックのみの印が付いているので、A の変更もロールバックされます（4-1）。
2. 呼び出し元には何も届かず（正常に戻る）、A の変更はコミットされます。B は別のトランザクションなので、B のロールバックは A に印を付けません（4-3、1.4.7「Understanding PROPAGATION_REQUIRES_NEW」）。

---

## 5. テストの `@Transactional` と `@Sql`

### 構文とルール

**テストのトランザクション**

- テストのメソッドやクラスに `@Transactional` を付けると、テストはトランザクションの中で動き、終わると既定でロールバックされます。`@Commit` を付けると、コミットされます [一次情報：Testing 3.5.9 Transaction Management](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-tx-enabling-transactions)、[一次情報：Testing「@Commit」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#spring-testing-annotation-commit)。
- テストから呼んだ Service の `@Transactional` は、ふつうはテストのトランザクションに参加します。伝播が REQUIRED・SUPPORTS 以外のときは、注意が要ります [一次情報：Testing 3.5.9「Test-managed Transactions」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-tx-test-managed-transactions)。
- `@BeforeTransaction`・`@AfterTransaction` を付けたメソッドは、テストのトランザクションの外で動きます。リファレンスは、テストの前の状態や、コミットしたあとの状態を確かめる用途を挙げています [一次情報：Testing 3.5.9「Running Code Outside of a Transaction」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-tx-before-and-after-tx)。
- `TestTransaction.end()` で、テストのトランザクションを途中で終わらせられます [一次情報：Testing 3.5.9「Programmatic Transaction Management」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-tx-programmatic-tx-mgt)。

**`@Sql`**

- `@Sql("data.sql")` のように相対パスで書くと、テストクラスと同じパッケージのクラスパスから読みます（例：`src/test/resources/com/example/permit/verify/data.sql`）。`/` で始めると、クラスパスの絶対パスです [一次情報：Testing 3.5.10「Path Resource Semantics」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-executing-sql-declaratively-script-resources)。
- 既定では、テストのメソッドの前に流れます。`executionPhase = AFTER_TEST_METHOD` で、後に流せます [一次情報：Testing 3.5.10「Script Execution Phases」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-executing-sql-declaratively-script-execution-phases)。
- **`@Sql` のトランザクション：** トランザクションマネージャーがある場合、既にトランザクションがあれば（テストの `@Transactional`）、その中で流れます。なければ、新しいトランザクションで流れて、すぐコミットされます [一次情報：Testing 3.5.10「Transaction management for @Sql」](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html#testcontext-executing-sql-declaratively-tx)、[ソース：SqlConfig.java L228-249](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/jdbc/SqlConfig.java#L228-L249)。テストに `@Transactional` があれば、`@Sql` で入れたデータもテストと一緒にロールバックされます。

### 実測

**5-0〜5-2 テストごとのロールバック**（`TestRollbackTest`：クラスに `@Transactional` と `@Sql("data.sql")`）

| 番号 | どこで見たか | テーブル |
|---|---|---|
| 5-0 | `@BeforeTransaction`（テストのトランザクションの外） | 空（`(none) / event=0 / log=0`） |
| 5-1 | テストの中で `changeStatus(201, …)` のあと | `201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1` |
| 5-0 | `@AfterTransaction`（テストのトランザクションの外） | 空 |
| 5-2 | 次のテストの中で `changeStatus(203, …)` のあと | `201=SCHEDULED, 202=DONE, 203=DONE / event=1`（5-1 の変更は残っていない） |
| 5-0 | `@AfterTransaction` | 空 |

[実測：verify/11-24/jdbc-template TestRollbackTest [5-0]〜[5-2]]

ログでは、テストごとに `Began transaction (1) for test context …` → `Participating in existing transaction` → `Executing SQL script from class path resource [com/example/permit/verify/data.sql]` → … → `Rolled back transaction for test` の順でした。`@Sql` のスクリプトは、テストのトランザクションに参加して流れています。

**5-3〜5-6 落とし穴**（`TestTransactionPitfallTest`。`TestTransaction.end()` でテストのトランザクションを終わらせてから、コミット済みの状態を見る）

| 番号 | したこと | 結果 |
|---|---|---|
| 5-3 | `@Commit` を付けて `changeStatus(201, …)` | `@Sql` のデータもテストの変更もコミットされた（`201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1`） |
| 5-4 | テストの中で、REQUIRES_NEW の `operationLog.record(…)` を呼ぶ | テストはロールバックされたが、**操作の記録は1行残った**（`(none) / event=0 / log=1`） |
| 5-5 | テストの中で、`rollbackFor` 付きの Service を呼び、検査例外を起こす | **テストの中では、変更がまだ見える**（`201=CANCELLED … / event=1`）。テストのトランザクションを終えると、空 |
| 5-6 | テストの中で、21文字の `note` で `changeStatus` を呼び、INSERT を失敗させる | そのあとの SELECT も失敗した。`UncategorizedSQLException`、SQLState `25P02`（`ERROR: current transaction is aborted, commands ignored until end of transaction block`） |

[実測：verify/11-24/jdbc-template TestTransactionPitfallTest [5-3]〜[5-6]]

- 5-3・5-4 で残った行は、`@AfterTransaction` で消しています。
- 5-4 は、リファレンスが「REQUIRED・SUPPORTS 以外の伝播には注意」と書いている場合です。REQUIRES_NEW は、テストのトランザクションに参加せず、別の接続でコミットします。
- 5-5 は、Service がテストのトランザクションに参加しているためです。Service の失敗で付くのは、ロールバックのみの印だけです（4節）。実際のロールバックは、テストが終わるときに起きます。**テストに `@Transactional` を付けたまま、「途中で例外が起きたら両方とも戻る」を、テストの中の SELECT で確かめることはできません。** 3節のテストに `@Transactional` を付けなかったのは、このためです。
- 5-6 は、PostgreSQL の動きです。トランザクションの中で SQL がエラーになると、そのトランザクションは中断された状態になり、ロールバックするまで、ほかのコマンドを受け付けません [一次情報：PostgreSQL 14 3.4 Transactions](https://www.postgresql.org/docs/14/tutorial-transactions.html)（"a transaction block that was put in aborted state by the system due to an error"）。`25P02` は `in_failed_sql_transaction` です [一次情報：PostgreSQL 14 Appendix A](https://www.postgresql.org/docs/14/errcodes-appendix.html)。
  - PostgreSQL の JDBC ドライバは、25P02 の例外の原因として、最初の失敗（`22001 value too long …`）をつないでいました。そのため、`getMostSpecificCause()` で一番奥の原因だけを出すと、2回目の SELECT の失敗なのに「value too long」と表示されます（最初の実行では、そう表示されて取り違えかけました）。例外を調べるときは、原因の連鎖を順にたどります。

### テストの書き方のまとめ

| 確かめたいこと | テストの形 |
|---|---|
| Repository の SQL が正しいか | `@Transactional` ＋ `@Sql`。テストごとにロールバックされるので、後始末が要らない |
| Service の `@Transactional` が、本当にコミット・ロールバックするか | テストに `@Transactional` を付けない。`@Sql` は、前に cleanup とデータ、後に cleanup（`executionPhase = AFTER_TEST_METHOD`）。`@Sql` のデータはコミットされるので、後始末が要る |
| REQUIRES_NEW を含む処理 | テストのロールバックでは消えない。後始末を書く |

### 確認問題

1. Repository のテストに `@Transactional` と `@Sql("applications.sql")` を付けました。テストが終わったあと、psql で申請のテーブルを見ると、何件ありますか（テストの前は0件とします）。
2. 「途中で例外が起きたら、申請も履歴も更新されていない」ことを確かめるテストに、`@Transactional` を付けました。例外のあとに、テストの中で申請を SELECT すると、どうなりますか。履歴の INSERT が DB のエラーで失敗した場合と、DB 以外の例外の場合に分けて答えてください。

### 解答

1. 0件です。`@Sql` のデータも、テストのトランザクションと一緒にロールバックされます（5-0〜5-2）。
2. 次のとおりです。
   - DB 以外の例外：テストの中では、まだ更新後の値が見えます。ロールバックは、テストが終わるときです（5-5）。
   - DB のエラー：SELECT 自体が `25P02` で失敗します（5-6）。

   どちらの場合も、テストには `@Transactional` を付けずに確かめます（3節）。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| verify プロジェクト | `verify/11-24/jdbc-template`（Maven。`mvn test` で20件） |
| ライブラリ | Spring Framework 5.3.20（`spring-context`・`spring-jdbc`・`spring-test`）、PostgreSQL JDBC ドライバ 42.7.14、JUnit 5.10.2 |
| JDK | 17（`C:\pleiades\2026-09\java\17`） |
| データベース | `study-postgres`（`postgres:14.2`）の `study` データベース、スキーマ `verify_1124_jdbc`（テストの起動時に作り直す。テストのあとは空） |
| ログ | spring-jcl から JUL に出し、`src/test/resources/logging.properties` でロガーごとのレベルを決めた |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| 現場で PostgreSQL にアクセスするライブラリ（JdbcTemplate か MyBatis か） | ユーザーが確認中 | 判明したら、MyBatis の場合はこの資料の差し替えを相談する |
| 現場のテストの書き方（テストに `@Transactional` を付けるか、`@Sql` を使うか、テスト用の DB をどう用意するか） | 現場のコードを見ていない | 参画後に、既存のテストを読む |
| 現場のログの設定（SQL やバインドした値をログに出しているか） | 現場の設定を見ていない | 参画後に、ログの設定ファイルを読む |

## 参照した一次情報

- Spring Framework 5.3.x Data Access（1.4.3 Rolling Back a Declarative Transaction、1.4.7 Transaction Propagation、2.1 Consistent Exception Hierarchy、3.3.1 Using JdbcTemplate、3.3.2 Using NamedParameterJdbcTemplate、3.8.3 Passing in Lists of Values for IN Clause）：https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html
- Spring Framework 5.3.x Testing（3.5.9 Transaction Management、3.5.10 Executing SQL Scripts、`@Commit`）：https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/testing.html
- Spring Framework v5.3.20 のソース：`DataAccessException.java`、`JdbcTemplate.java`、`DataAccessUtils.java`、`NamedParameterUtils.java`、`StatementCreatorUtils.java`、`SQLStateSQLExceptionTranslator.java`、`AbstractPlatformTransactionManager.java`、`SqlConfig.java`（https://github.com/spring-projects/spring-framework/tree/v5.3.20）
- PostgreSQL JDBC ドライバ REL42.7.14 のソース：`PGProperty.java`（https://github.com/pgjdbc/pgjdbc/tree/REL42.7.14）
- PostgreSQL 14 Documentation 3.4 Transactions：https://www.postgresql.org/docs/14/tutorial-transactions.html
- PostgreSQL 14 Documentation Appendix A. PostgreSQL Error Codes：https://www.postgresql.org/docs/14/errcodes-appendix.html
