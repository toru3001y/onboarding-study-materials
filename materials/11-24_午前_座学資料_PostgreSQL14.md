# 11/24（火）午前 座学資料：PostgreSQL 14 の SQL

演習に入る前に読む資料です。午前の課題では、11/22 に用意した `study-postgres`（`postgres:14.2`）に、申請・申請者・審査履歴の3テーブルを作ります。そのうえで、開発中のデータ確認に使う SQL（JOIN、状態別の集計、審査履歴の最新行の取得、更新前後の比較）を psql で書きます。午後は、Repository を `NamedParameterJdbcTemplate` で実装し、`@Transactional` で更新をまとめます（午後の資料）。

この資料では、午前の SQL に必要なことを次の順に扱います。

- JOIN：INNER と LEFT、条件を `ON` と `WHERE` のどちらに書くか
- 集計：`GROUP BY`・`HAVING`、`count(*)` と `count(列)`、`FILTER`
- グループごとの最新行：`DISTINCT ON` と `row_number()`
- 更新系：`INSERT`・`UPDATE`・`DELETE`、`RETURNING`、更新前と更新後を並べる
- トランザクション分離レベルの既定値と MVCC

例は、演習の答えにならないよう、同じ形の別の題材（審査員・審査予定・審査予定の状態の履歴）にしました。資料の SQL は、すべて `study-postgres` で実行して確かめています。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 準備：例のテーブルと psql | 5分 |
| 1 | JOIN | 8分 |
| 2 | 集計 | 8分 |
| 3 | グループごとの最新行 | 8分 |
| 4 | 更新系と `RETURNING` | 8分 |
| 5 | 分離レベルの既定値と MVCC | 8分 |

- 1〜5節には確認問題があります。解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：PostgreSQL 14 のドキュメント（`postgresql.org/docs/14`）
  - `[実測：verify/11-24/postgres-sql log/… 1-3]`：`study-postgres` で実行した結果。番号は SQL のコメントに付けた番号（`-- 1-3 …`）で、ログの中でその番号を探すと、実行した SQL と結果が並んでいます
- 例のテーブルは、`study-postgres` の `study` データベースのスキーマ `verify_1124` に残してあります。psql で同じ SQL を打って確かめられます。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| 申請・申請者・審査履歴の3テーブルを作る | 0（同じ形の例） |
| JOIN、状態別の集計、審査履歴の最新行の取得、更新前後の比較の SQL を書く | 1、2、3、4 |
| 途中で例外が起きたとき、申請も履歴も更新されていないことを SQL で確認できる | 4（`BEGIN`〜`ROLLBACK`）、5。Spring 側は午後の資料 |

---

## 0. 準備：例のテーブルと psql

### 接続

```
docker exec -it study-postgres psql -U postgres -d study
```

コンテナの中の psql での接続です（11/22 の資料1節。パスワードは使わない）。接続したら、例のテーブルのスキーマを検索パスに入れます。

```sql
SET search_path TO verify_1124;
```

`search_path` は、スキーマ名を付けずにテーブル名を書いたときに探すスキーマの順番です。先頭のスキーマには、スキーマ名を付けずに作ったテーブルも置かれます [一次情報：PostgreSQL 14 5.9.3 The Schema Search Path](https://www.postgresql.org/docs/14/ddl-schemas.html#DDL-SCHEMAS-PATH)。

### 例のテーブル

```sql
CREATE TABLE reviewer (                -- 審査員
    id   integer PRIMARY KEY,
    name text    NOT NULL
);
CREATE TABLE review_schedule (         -- 審査予定
    id          integer PRIMARY KEY,
    reviewer_id integer REFERENCES reviewer (id),  -- NULL は審査員が未割り当て
    review_date date    NOT NULL,
    status      text    NOT NULL                   -- SCHEDULED / DONE / CANCELLED
);
CREATE TABLE review_schedule_event (   -- 審査予定の状態の履歴
    id          integer   PRIMARY KEY,
    schedule_id integer   NOT NULL REFERENCES review_schedule (id),
    status      text      NOT NULL,
    changed_at  timestamp NOT NULL,
    note        text
);
```

| テーブル | データ |
|---|---|
| `reviewer` | 1 Sato、2 Suzuki、3 Tanaka（審査予定が1件もない） |
| `review_schedule` | 101（Sato、SCHEDULED）、102（Sato、DONE）、103（Suzuki、CANCELLED）、104（Suzuki、SCHEDULED）、105（審査員なし、SCHEDULED、履歴もない） |
| `review_schedule_event` | 7件。104 には、`changed_at` が同じ（2026-11-02 10:00）履歴が2件ある |

全体は `verify/11-24/postgres-sql/sql/00-schema.sql` にあります。データを元に戻したいときは、Git Bash でこのファイルを流します（`docker exec -i study-postgres psql -U postgres -d study < sql/00-schema.sql`）。

### psql は既定で自動コミット

psql の `AUTOCOMMIT` は既定で on で、SQL は1つずつ成功した時点でコミットされます。コミットを遅らせるには `BEGIN` を打ちます [一次情報：PostgreSQL 14 psql「Variables」AUTOCOMMIT](https://www.postgresql.org/docs/14/app-psql.html#APP-PSQL-VARIABLES)。更新系を試すときは、次の形にすると元に戻せます（4節で実測）。

```sql
BEGIN;
UPDATE ...;
SELECT ...;   -- 結果を確かめる
ROLLBACK;
```

---

## 1. JOIN

### 構文とルール

| 書き方 | 結果 |
|---|---|
| `A JOIN B ON 条件`（INNER） | 両方に対応する行がある組だけ |
| `A LEFT JOIN B ON 条件` | INNER の結果に加えて、B に対応する行がない A の行も、B の列を NULL にして残す |

[一次情報：PostgreSQL 14 7.2.1.1 Joined Tables](https://www.postgresql.org/docs/14/queries-table-expressions.html#QUERIES-JOIN)

LEFT JOIN では、条件を `ON` に書くか `WHERE` に書くかで結果が変わります。`ON` の条件は結合の前に、`WHERE` の条件は結合のあとに処理されるためです。INNER JOIN では違いが出ませんが、外部結合では大きく違います [一次情報：PostgreSQL 14 7.2.1.1 Joined Tables](https://www.postgresql.org/docs/14/queries-table-expressions.html#QUERIES-JOIN)（「a restriction placed in the ON clause is processed before the join, while a restriction placed in the WHERE clause is processed after the join」）。

### 実測

```sql
-- 1-3 条件を ON に書く
SELECT r.name, s.id, s.status
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id AND s.status = 'SCHEDULED'
 ORDER BY r.id, s.id;

-- 1-4 同じ条件を WHERE に書く
SELECT r.name, s.id, s.status
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 WHERE s.status = 'SCHEDULED'
 ORDER BY r.id, s.id;
```

| SQL | 結果 |
|---|---|
| 1-1 `review_schedule JOIN reviewer` | 4行。審査員が未割り当ての 105 は出ない |
| 1-2 `review_schedule LEFT JOIN reviewer` | 5行。105 も出て、`name` は NULL |
| 1-3 条件を `ON` に書く | 3行。Sato 101、Suzuki 104、**Tanaka（`id`・`status` が NULL）** |
| 1-4 条件を `WHERE` に書く | 2行。Sato 101、Suzuki 104。Tanaka は、結合のあとで `s.status = 'SCHEDULED'` が NULL になり、消える |

[実測：verify/11-24/postgres-sql log/01-join.log 1-1〜1-4]

「予定がない審査員も一覧に出したい」なら 1-3 の書き方です。1-4 は、LEFT JOIN と書いていても、結果は INNER JOIN と同じになります。

### 確認問題

1. 審査予定の一覧（105 を含む全件）に、審査員の名前を付けて出したいとします。`JOIN` と `LEFT JOIN` のどちらを使いますか。
2. 1-4 の SQL で Tanaka を残したいとき、どこを直しますか。

### 解答

1. `LEFT JOIN` です（`FROM review_schedule s LEFT JOIN reviewer r …`）。`JOIN` だと 105 が消えます（1-1・1-2）。
2. `WHERE s.status = 'SCHEDULED'` を、`ON` の条件に移します（1-3）。

---

## 2. 集計

### 構文とルール

- `GROUP BY` で行をグループにまとめ、`HAVING` で、まとめたあとのグループを集計した値で絞ります。`WHERE` は、グループにまとめる前の行を絞ります [一次情報：PostgreSQL 14 7.2.3 The GROUP BY and HAVING Clauses](https://www.postgresql.org/docs/14/queries-table-expressions.html#QUERIES-GROUP)。
- `count(*)` は入力の行の数、`count(式)` は、式が NULL でない行の数です [一次情報：PostgreSQL 14 9.21 Aggregate Functions](https://www.postgresql.org/docs/14/functions-aggregate.html#FUNCTIONS-AGGREGATE-TABLE)。
- `count` 以外の集計関数は、対象の行がないと NULL を返します。`sum` も 0 ではなく NULL です [一次情報：同](https://www.postgresql.org/docs/14/functions-aggregate.html)。
- 集計関数に `FILTER (WHERE 条件)` を付けると、条件に合う行だけがその関数に渡ります [一次情報：PostgreSQL 14 4.2.7 Aggregate Expressions](https://www.postgresql.org/docs/14/sql-expressions.html#SYNTAX-AGGREGATES)。

### 実測

```sql
-- 2-2 審査員ごとの件数
SELECT r.name, count(*) AS count_star, count(s.id) AS count_id
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 GROUP BY r.id, r.name
 ORDER BY r.id;

-- 2-3 状態ごとの件数を横に並べる
SELECT r.name,
       count(s.id) FILTER (WHERE s.status = 'SCHEDULED') AS scheduled,
       count(s.id) FILTER (WHERE s.status = 'DONE')      AS done,
       count(s.id) FILTER (WHERE s.status = 'CANCELLED') AS cancelled
  FROM reviewer r
  LEFT JOIN review_schedule s ON s.reviewer_id = r.id
 GROUP BY r.id, r.name
 ORDER BY r.id;
```

| SQL | 結果 |
|---|---|
| 2-1 状態別の件数（`GROUP BY status`） | CANCELLED 1、DONE 1、SCHEDULED 3 |
| 2-2 審査員ごと | Sato 2・2、Suzuki 2・2、**Tanaka は `count(*)` が 1、`count(s.id)` が 0** |
| 2-3 `FILTER` | Sato 1・1・0、Suzuki 1・0・1、Tanaka 0・0・0 |
| 2-4 `HAVING count(s.id) >= 2` | Sato と Suzuki |
| 2-5 対象が0行（`WHERE status = 'NO_SUCH_STATUS'`） | `count(*)`・`count(id)` は 0、`sum(id)` は NULL、`coalesce(sum(id), 0)` は 0 |
| 2-6 `WHERE status IN ('SCHEDULED', 'NO_SUCH_STATUS') GROUP BY status` | SCHEDULED の1行だけ。0件の状態の行は出ない |

[実測：verify/11-24/postgres-sql log/02-aggregate.log 2-1〜2-6]

- 2-2 の Tanaka は、LEFT JOIN で「審査予定の列がすべて NULL の行」が1行作られます。`count(*)` はその行を数えるので 1 になります。LEFT JOIN のあとで件数を数えるときは、右側のテーブルの列（主キーなど）を `count` に渡します。
- 2-6 のように、データに1件もない状態は、`GROUP BY` の結果に行として出てきません。「0件も表示したい」ときは、2-3 のように、全件ある側（審査員など）から LEFT JOIN するか、`FILTER` で列に並べます。

### 確認問題

1. 申請者ごとの申請件数を出す SQL で、申請が1件もない申請者が `1` と表示されました。何が原因と考えられますか。
2. 「審査が2件以上ある審査員」を出すのに、`WHERE count(s.id) >= 2` と書きました。どうなりますか。どう直しますか。

### 解答

1. LEFT JOIN のあとで `count(*)` を使っていることです。右側の列（申請の主キーなど）で `count(列)` にすれば 0 になります（2-2）。
2. エラーになります。集計関数を書けるのは SELECT の列の並びと `HAVING` だけで、`WHERE` は集計より前に評価されるからです [一次情報：PostgreSQL 14 4.2.7 Aggregate Expressions](https://www.postgresql.org/docs/14/sql-expressions.html#SYNTAX-AGGREGATES)。`HAVING count(s.id) >= 2` にします（2-4）。

---

## 3. グループごとの最新行

### 構文とルール

**`DISTINCT ON`**（PostgreSQL の拡張。標準 SQL にはない [一次情報：PostgreSQL 14 SELECT「Compatibility」](https://www.postgresql.org/docs/14/sql-select.html)）

- `SELECT DISTINCT ON (式) …` は、式が同じ行の組ごとに、最初の1行だけを残します。
- どの行が「最初」になるかは、`ORDER BY` で決めないと予測できません。
- `DISTINCT ON` の式は、`ORDER BY` の左側の式と一致していなければなりません。

[一次情報：PostgreSQL 14 7.3.3 DISTINCT](https://www.postgresql.org/docs/14/queries-select-lists.html#QUERIES-DISTINCT)、[一次情報：PostgreSQL 14 SELECT「DISTINCT Clause」](https://www.postgresql.org/docs/14/sql-select.html#SQL-DISTINCT)

**`row_number()`**（窓関数）

- `row_number() OVER (PARTITION BY … ORDER BY …)` は、パーティションの中での行の番号を 1 から返します [一次情報：PostgreSQL 14 9.22 Window Functions](https://www.postgresql.org/docs/14/functions-window.html)。
- 番号が 1 の行だけを外側の `WHERE` で残せば、グループごとの最新行になります。窓関数は、グループ化・集計・`HAVING` のあとに計算され [一次情報：PostgreSQL 14 7.2.5 Window Function Processing](https://www.postgresql.org/docs/14/queries-table-expressions.html#QUERIES-WINDOW)、書けるのは SELECT の列の並びと `ORDER BY` だけです [一次情報：PostgreSQL 14 4.2.8 Window Function Calls](https://www.postgresql.org/docs/14/sql-expressions.html#SYNTAX-WINDOW-FUNCTIONS)。同じ SELECT の `WHERE` では使えないので、副問い合わせにします。

### 実測

```sql
-- 3-2 DISTINCT ON
SELECT DISTINCT ON (schedule_id) schedule_id, id AS event_id, status, changed_at, note
  FROM review_schedule_event
 ORDER BY schedule_id, changed_at DESC, id DESC;

-- 3-3 row_number()
SELECT schedule_id, event_id, status, changed_at, note
  FROM (SELECT schedule_id, id AS event_id, status, changed_at, note,
               row_number() OVER (PARTITION BY schedule_id ORDER BY changed_at DESC, id DESC) AS rn
          FROM review_schedule_event) e
 WHERE rn = 1
 ORDER BY schedule_id;
```

| SQL | 結果 |
|---|---|
| 3-1 同着の確認（`GROUP BY schedule_id, changed_at HAVING count(*) > 1`） | 104 の 2026-11-02 10:00 に2件 |
| 3-2 `DISTINCT ON` | 4行（101→1、102→3、103→5、104→**7**） |
| 3-3 `row_number()` | 3-2 と同じ4行 |
| 3-4 審査予定の一覧に、3-2 を LEFT JOIN | 5行。履歴のない 105 は、最新の履歴の列が NULL |
| 3-5 `DISTINCT ON (schedule_id)` で、`ORDER BY changed_at DESC, schedule_id` | `ERROR:  SELECT DISTINCT ON expressions must match initial ORDER BY expressions` |

[実測：verify/11-24/postgres-sql log/03-latest.log 3-1〜3-5]

- 104 は、`changed_at` が同じ履歴が2件あります（6 と 7）。`ORDER BY` に `id DESC` を足して、同着のときは `id` の大きいほうを最新と決めました。`changed_at DESC` だけでは、どちらが残るかを SQL で決めていないことになります。DISTINCT ON について、ドキュメントは「ORDER BY で決めないと予測できない」としています。
- 実際のテーブルで同着が起きうるかは、日時の列の精度と、履歴を入れるコードしだいです。演習の審査履歴でも、同着のときにどちらを最新とするかを決めて、`ORDER BY` に書いてください。

### 確認問題

1. 3-2 の `ORDER BY` を `schedule_id, changed_at` に変えると、何が返りますか。
2. 3-3 の `WHERE rn = 1` を、内側の SELECT の `WHERE` に書けないのはなぜですか。

### 解答

1. 予定ごとに、`changed_at` がいちばん古い履歴が返ります。`DISTINCT ON` は、`ORDER BY` で並べたときの最初の1行を残すからです。
2. 窓関数を書けるのは、SELECT の列の並びと `ORDER BY` だけだからです（4.2.8）。窓関数は、`WHERE` で行を絞ったあとに計算されます（7.2、7.2.5）。

---

## 4. 更新系と `RETURNING`

### 構文とルール

- `UPDATE` の `WHERE` を省くと、テーブルのすべての行が更新されます [一次情報：PostgreSQL 14 6.2 Updating Data](https://www.postgresql.org/docs/14/dml-update.html)。
- `INSERT`・`UPDATE`・`DELETE` には `RETURNING` を付けられ、変更した行のデータを返します。返る値は次のとおりです [一次情報：PostgreSQL 14 6.4 Returning Data from Modified Rows](https://www.postgresql.org/docs/14/dml-returning.html)。

| 文 | `RETURNING` で返る値 |
|---|---|
| `INSERT` | 入った行（既定値で決まった列も含む） |
| `UPDATE` | 更新後の行 |
| `DELETE` | 消した行 |

- `WITH` の中に更新系の文を書くと、`WITH` の中の文と本体の SELECT は、すべて同じスナップショットで実行されます。そのため互いの変更が見えず、変更を受け渡す方法は `RETURNING` だけです [一次情報：PostgreSQL 14 7.8.4 Data-Modifying Statements in WITH](https://www.postgresql.org/docs/14/queries-with.html#QUERIES-WITH-MODIFYING)。これを使うと、更新前と更新後を1つの SQL で並べられます。

### 実測（すべて `BEGIN`〜`ROLLBACK` の中）

```sql
-- 4-3 更新前と更新後を並べる
WITH before AS (
         SELECT id, review_date FROM review_schedule WHERE id = 104
     ),
     after AS (
         UPDATE review_schedule SET review_date = review_date + 7 WHERE id = 104
         RETURNING id, review_date
     )
SELECT b.id, b.review_date AS before_date, a.review_date AS after_date
  FROM before b JOIN after a USING (id);
```

| SQL | 結果 |
|---|---|
| 4-1 `INSERT … RETURNING id, schedule_id, status` | 入れた行（8、101、DONE）が返り、`INSERT 0 1` |
| 4-2 `UPDATE … WHERE id = 101 RETURNING id, status` | 更新後の値（101、DONE）が返り、`UPDATE 1` |
| 4-3 `WITH` で更新前と更新後 | `before_date` 2026-12-14、`after_date` 2026-12-21 |
| 4-4 `DELETE … RETURNING` | 消した行（8、101、DONE）が返り、`DELETE 1` |
| 4-5 `WHERE` を付け忘れた `UPDATE review_schedule SET status = 'CANCELLED'` | `UPDATE 5`。すべての行が CANCELLED |
| 4-6 `ROLLBACK` のあと | 5行とも元の状態、履歴は7件 |

[実測：verify/11-24/postgres-sql log/04-update.log 4-1〜4-6]

- 更新のあとに psql が出す `UPDATE 1`・`UPDATE 5` は、更新した行の数です（値が変わらなかった行も含む） [一次情報：PostgreSQL 14 UPDATE「Outputs」](https://www.postgresql.org/docs/14/sql-update.html)。想定した件数と違ったら、`COMMIT` する前に `ROLLBACK` します。
- スケジュールの「更新前後の比較」は、4-3 の形にするか、更新の前と後に同じ SELECT を打って見比べます。

### 確認問題

1. `BEGIN` を打たずに、psql で 4-5 の `UPDATE` を実行しました。`ROLLBACK` で戻せますか。
2. 4-2 の `RETURNING` で、更新前の `status` を返すことはできますか。

### 解答

1. 戻せません。psql は既定で自動コミットなので、`UPDATE` が成功した時点でコミットされています（0節）。`BEGIN` を打ってから試します。
2. `UPDATE` の `RETURNING` が返すのは更新後の値です（6.4）。更新前の値が要るときは、4-3 のように `WITH` で更新前の SELECT と並べます。

---

## 5. 分離レベルの既定値と MVCC

### 構文とルール

- PostgreSQL の分離レベルの既定値は Read Committed です [一次情報：PostgreSQL 14 13.2.1 Read Committed Isolation Level](https://www.postgresql.org/docs/14/transaction-iso.html#XACT-READ-COMMITTED)。`study-postgres` の `default_transaction_isolation` も `read committed` でした [実測：verify/11-24/postgres-sql log/environment.log]。
- **SELECT が見るもの：** Read Committed の SELECT は、その SELECT が始まる前にコミットされたデータだけを見ます。まだコミットされていないデータは見ません。ただし、自分のトランザクションの中で行った更新は見えます。同じトランザクションの中でも、2回の SELECT の間に他のトランザクションがコミットすれば、2回目は違う結果になります [一次情報：同](https://www.postgresql.org/docs/14/transaction-iso.html#XACT-READ-COMMITTED)。
- **読む側と書く側：** PostgreSQL は MVCC（多版型の同時実行制御）で、読むためのロックと書くためのロックがぶつかりません。読む側は書く側を待たず、書く側も読む側を待ちません [一次情報：PostgreSQL 14 13.1 Introduction](https://www.postgresql.org/docs/14/mvcc-intro.html)。
- **同じ行を更新するとき：** `UPDATE` の対象の行を、他のトランザクションがすでに更新していた場合は、そのトランザクションがコミットかロールバックするまで待ちます。コミットされたら、更新後の行で `WHERE` の条件を評価し直し、まだ合えば、更新後の行に対して更新します [一次情報：PostgreSQL 14 13.2.1 Read Committed Isolation Level](https://www.postgresql.org/docs/14/transaction-iso.html#XACT-READ-COMMITTED)。

### 実測：2つのセッション

psql を2つ同時に動かしました。セッション A が 104 を DONE に更新し、コミットせずに4秒待ちます。その間に、セッション B が 104 を読み、「SCHEDULED なら CANCELLED にする」`UPDATE` を実行します（時刻はコンテナの UTC）。

| 時刻 | セッション A | セッション B |
|---|---|---|
| 20:22:59.748 | `BEGIN`、`UPDATE … SET status = 'DONE' WHERE id = 104`（未コミット）。自分の SELECT では DONE が見える | |
| 20:23:00.749 | | `BEGIN`、`SELECT` → **SCHEDULED**（待たずに、コミット済みの値を読んだ） |
| 20:23:00.750 | | `UPDATE … SET status = 'CANCELLED' WHERE id = 104 AND status = 'SCHEDULED'` を開始 → **待つ** |
| 20:23:03.752 | `COMMIT` | |
| 20:23:03.754 | | `UPDATE` が終わる。**`UPDATE 0`**（`RETURNING` も0行） |
| （そのあと） | | 同じトランザクションの `SELECT` → **DONE** |

[実測：verify/11-24/postgres-sql log/05-session-a.log・05-session-b.log。どちらも `transaction_isolation` は `read committed`]

- B の `SELECT` は、A の未コミットの更新を見ず、A を待ちもしませんでした（13.1、13.2.1）。
- B の `UPDATE` は、A の `COMMIT` の直後まで約3秒待ちました。そのあと、更新後の行（DONE）で `status = 'SCHEDULED'` を評価し直して、0件になりました（13.2.1）。
- B は、同じトランザクションの中で、最初の `SELECT` では SCHEDULED、最後の `SELECT` では DONE を見ました。Read Committed では、SELECT ごとにその時点のコミット済みのデータを見るからです。

スケジュールの完了条件「途中で例外が起きたとき、申請も履歴も更新されていないことを SQL で確認できる」は、この性質を使います。アプリのトランザクションがロールバックされれば、別の psql から SELECT しても、更新前の値のままに見えます。Spring の `@Transactional` でのロールバックは、午後の資料で扱います。

### 確認問題

1. アプリのトランザクションが申請を更新したあと、コミットする前に止まっています（ブレークポイントなど）。この間に psql で同じ申請を SELECT すると、どちらの値が見えますか。psql の SELECT は待たされますか。
2. 同じ間に、psql で同じ申請を `UPDATE` するとどうなりますか。

### 解答

1. 更新前の（コミット済みの）値が見えます。SELECT は待たされません（5-1 の B の SELECT）。
2. アプリのトランザクションがコミットかロールバックするまで待たされます（5-2 の B の UPDATE）。コミットされたら、更新後の行で `WHERE` を評価し直します。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| データベース | `study-postgres`（`postgres:14.2`。`PostgreSQL 14.2 (Debian 14.2-1.pgdg110+1)`）。`study` データベースのスキーマ `verify_1124` |
| 接続 | コンテナの中の psql（`docker exec -i study-postgres psql -U postgres -d study`、Unix ソケット） |
| 設定 | `default_transaction_isolation` は `read committed`、`TimeZone` は `Etc/UTC`（`log/environment.log`） |
| verify プロジェクト | `verify/11-24/postgres-sql`（Maven ではない。`run.sh` で SQL を流し、出力を `log/` に残した。`mvn test` の対象外） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| 現場で PostgreSQL を何に使っているか（メインのデータストアは Elasticsearch） | スケジュールの「現場に聞くこと」 | 参画後に確かめる |
| 現場の PostgreSQL の分離レベルの設定（既定のままか） | 現場の設定を見ていない | 参画後に、現場の DB で `SHOW default_transaction_isolation;` を打つ |
| 現場のテーブルの設計（履歴のテーブルがあるか、日時の列の精度、同着が起きうるか） | 現場のテーブルを見ていない | 参画後に確かめる |

## 参照した一次情報

- PostgreSQL 14 Documentation 5.9 Schemas：https://www.postgresql.org/docs/14/ddl-schemas.html
- PostgreSQL 14 Documentation 6 Data Manipulation（6.2 Updating Data、6.4 Returning Data from Modified Rows）：https://www.postgresql.org/docs/14/dml.html
- PostgreSQL 14 Documentation 7 Queries（7.2 Table Expressions、7.3 Select Lists、7.8 WITH Queries）：https://www.postgresql.org/docs/14/queries.html
- PostgreSQL 14 Documentation 4.2.7 Aggregate Expressions、4.2.8 Window Function Calls：https://www.postgresql.org/docs/14/sql-expressions.html
- PostgreSQL 14 Documentation 9.21 Aggregate Functions：https://www.postgresql.org/docs/14/functions-aggregate.html
- PostgreSQL 14 Documentation 9.22 Window Functions：https://www.postgresql.org/docs/14/functions-window.html
- PostgreSQL 14 Documentation 13 Concurrency Control（13.1 Introduction、13.2 Transaction Isolation）：https://www.postgresql.org/docs/14/mvcc.html
- PostgreSQL 14 Documentation SELECT：https://www.postgresql.org/docs/14/sql-select.html
- PostgreSQL 14 Documentation UPDATE：https://www.postgresql.org/docs/14/sql-update.html
- PostgreSQL 14 Documentation psql：https://www.postgresql.org/docs/14/app-psql.html
