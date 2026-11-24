# verify/11-24/jdbc-template

`11-24_午後_座学資料_JdbcTemplateとSql.md` の記述を確かめるプロジェクトです。Boot は使わず、`DataSourceTransactionManager` と `NamedParameterJdbcTemplate` で、Docker の `study-postgres`（PostgreSQL 14.2）に対して確かめます。

題材は「審査予定」と「審査予定の状態の履歴」です。11/24 の演習（申請と審査履歴）の答えにならないよう、同じ形の別の題材にしています。

## 使ったデータベース

- `study` データベースのスキーマ `verify_1124_jdbc` を使います。接続の URL に `currentSchema=verify_1124_jdbc` を付けています。
- テストのコンテキストの起動時に、`schema.sql` でスキーマを作り直します（`DROP SCHEMA IF EXISTS … CASCADE` → `CREATE SCHEMA`）。
- テストが終わると、テーブルは空になります。コミットされる行は、`cleanup.sql` と `@AfterTransaction` で消しています。
- スキーマは残しています（承認済み）。午前の `verify_1124` と、`public`（11/16 の `study_notice_log`）には触っていません。

## 構成

| パッケージ・パス | クラス・ファイル | 役割 |
| --- | --- | --- |
| `com.example.permit.review` | `ReviewScheduleRepository` | `NamedParameterJdbcTemplate` と `RowMapper` で `review_schedule` を読み書きする。`IN (:ids)` もここ |
| | `ReviewScheduleEventRepository` | 履歴を1行足す |
| | `ReviewScheduleService` | 状態の UPDATE と履歴の INSERT を `@Transactional` でまとめる。検査例外・`rollbackFor`・伝播の例のメソッドもここ |
| | `StatusRule` | 状態を変えてよいかの確認（REQUIRED と REQUIRES_NEW の2つ） |
| | `OperationLogService` | 操作の記録（REQUIRES_NEW） |
| | `ReviewNotifier`・`NotifyException` | 通知と、その失敗（検査例外） |
| `com.example.permit.verify`（test） | `TestConfig` | DataSource・`DataSourceInitializer`・テンプレート・トランザクションマネージャー |
| | `RecordingNotifier` | 次の1回だけ `NotifyException` を投げられる通知 |
| | `Db` | テーブルの状態を1行の文字列にする、コミットされた行を消す |
| `src/test/resources` | `schema.sql` | スキーマとテーブル |
| | `com/example/permit/verify/data.sql`・`cleanup.sql` | `@Sql` で流すデータと後始末 |
| | `logging.properties` | JUL の設定。実行した SQL、バインドした値、トランザクション、`@Sql` のログを出す |

## 動かし方

```bash
docker start study-postgres
export JAVA_HOME='C:\pleiades\2026-09\java\17'
export STUDY_PG_PASSWORD="$(cat ~/claude-backup/study-postgres.pw)"
mvn -B test        # → log/mvn-test.log（20件）
unset STUDY_PG_PASSWORD
```

`STUDY_PG_PASSWORD` が未設定なら、すべてのテストクラスがスキップされます（`@EnabledIfEnvironmentVariable`）。

## 確かめたこと

テストは、`[3-2]` のような番号を付けて結果を出力します。`log/mvn-test.log` でその番号を探すと、直前に、実行された SQL とトランザクションのログが並んでいます。

| 番号 | テスト | 確かめたこと | 結果 |
| --- | --- | --- | --- |
| 1-1〜1-5 | `JdbcTemplateBasicsTest` | `RowMapper`、`queryForObject` の件数、`update` の戻り値 | 0行は `EmptyResultDataAccessException`、2行は `IncorrectResultSizeDataAccessException`。`update` は 1 と 0 |
| 2-1・2-2 | `JdbcTemplateBasicsTest` | `IN (:ids)` | `IN (?, ?)` に展開される。空のリストは `IN ()` になり `BadSqlGrammarException` |
| 3-1〜3-4 | `ServiceRollbackTest` | 2つのテーブルの更新、途中の失敗、検査例外、`rollbackFor` | 履歴の INSERT の失敗で UPDATE も戻る。検査例外では両方ともコミットされる。`rollbackFor` なら両方とも戻る |
| 4-1 | `PropagationTest` | REQUIRED の内側の例外を catch | `UnexpectedRollbackException`。何も残らない |
| 4-2 | `PropagationTest` | REQUIRES_NEW の記録のあと、外側が失敗 | 記録だけが残る |
| 4-3 | `PropagationTest` | REQUIRES_NEW の内側の例外を catch | 例外は届かず、外側はコミットされる |
| 5-0〜5-2 | `TestRollbackTest` | テストの `@Transactional` と `@Sql` | テストの中では見え、テストの前後（`@BeforeTransaction`・`@AfterTransaction`）では空 |
| 5-3〜5-6 | `TestTransactionPitfallTest` | `@Commit`、REQUIRES_NEW、テストの中での Service のロールバック、SQL の失敗のあと | `@Commit` でコミット。REQUIRES_NEW の行は残る。テストの中では Service のロールバックがまだ起きていない。SQL の失敗のあとは `25P02` |

`Service` のコミット・ロールバックを確かめるテスト（3節・4節）には、`@Transactional` を付けていません。付けると、Service がテストのトランザクションに参加し、実際のロールバックはテストの終わりまで起きないためです（5-5）。

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | 17（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0 |
| ライブラリ | Spring Framework 5.3.20、PostgreSQL JDBC ドライバ 42.7.14、JUnit 5.10.2 |
| データベース | `study-postgres`（`postgres:14.2`）。ホストの `127.0.0.1:55432` |
