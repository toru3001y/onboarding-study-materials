# verify/11-27/dynamic-sql

`11-27_座学資料_動的SQLとページング.md` の記述を確かめるプロジェクトです。Boot は使わず、`NamedParameterJdbcTemplate` で、Docker の `study-postgres`（PostgreSQL 14.2）に対して確かめます。

題材は「審査予定の検索（状態・審査日の範囲・審査員名の部分一致、ページングと総件数）」です。11/27 の演習（申請の一覧）の答えにならないよう、同じ形の別の題材にしています。

## 使ったデータベース

- `study` データベースのスキーマ `verify_1127` を使います。接続の URL に `currentSchema=verify_1127` を付けています。
- テストのコンテキストの起動時に、`schema.sql` でスキーマを作り直します（`DROP SCHEMA IF EXISTS … CASCADE` → `CREATE SCHEMA`）。
- データ（`data.sql`、12件）は `@Sql` でテストごとに入れ、テストのトランザクションでロールバックします。テストのあとはテーブルが空です（`log/after-test.log`）。スキーマは残しています（承認済み）。
- ほかのスキーマ（`verify_1124`、`verify_1124_jdbc`、`public`）には触っていません。

## 構成

| パッケージ・パス | クラス・ファイル | 役割 |
| --- | --- | --- |
| `com.example.permit.schedule` | `ScheduleSearchCondition` | 検索条件（状態、審査日の開始・終了、審査員名、ページ、件数）。null・空文字の項目は条件にしない |
| | `ReviewScheduleSearchRepository` | 条件のある項目だけを `AND` でつないで WHERE を作る。件数の SQL とページの SQL に同じ WHERE を使う。0件ならページの SQL を流さない |
| | `LikeEscape` | `\`・`%`・`_` の前に `\` を付ける（SQL 側は `ESCAPE '\'`） |
| | `PageResult`・`ReviewSchedule` | 結果の record |
| `com.example.permit.verify`（test） | `TestConfig` | DataSource・`DataSourceInitializer`・テンプレート・トランザクションマネージャー（11/24 午後と同じ形） |
| | `SearchTest` | 条件の組み立て、日付の境界、ページングと総件数 |
| | `LikeTest` | `LIKE` のエスケープ |
| | `PitfallTest` | 文字列の連結、null のパラメーター（トランザクションの中）、`ORDER BY` のない順番 |
| | `NullParameterOutsideTransactionTest` | null のパラメーター（トランザクションの外） |
| | `EnvironmentTest` | テストを動かす JVM の既定の文字コード |
| `src/test/resources` | `schema.sql`、`com/example/permit/verify/data.sql`、`logging.properties` | スキーマとテーブル、データ、JUL の設定（実行した SQL とバインドした値を出す） |

## 動かし方

```bash
docker start study-postgres
export STUDY_PG_PASSWORD="$(cat ~/claude-backup/study-postgres.pw)"
bash run.sh        # → log/
unset STUDY_PG_PASSWORD
```

`STUDY_PG_PASSWORD` が未設定なら、DB を使うテストクラスはスキップされます（`@EnabledIfEnvironmentVariable`）。

## 確かめたこと

テストは、`[1-2]` のような番号を付けて結果を出力します。`log/mvn-test.log` でその番号を探すと、直前に、実行された SQL とバインドされた値が並んでいます。

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1-1 | 条件なし | `SELECT count(*) FROM review_schedule`（WHERE なし）と、`… ORDER BY review_date, id LIMIT ? OFFSET ?`。12件、1ページ目は id 1〜5 |
| 1-2 | 全条件（状態・開始日・終了日・審査員名） | `WHERE status = ? AND review_date >= ? AND review_date <= ? AND reviewer LIKE ? ESCAPE '\'`。値は `PLANNED`、`2026-12-01`、`2026-12-05`、`%鈴木%`。1件 |
| 1-3 | 0件 | 件数の SQL だけが流れ、ページの SQL は流れない |
| 1-4 | 日付の境界（`@ParameterizedTest`） | 開始日・終了日と同じ日の行は含まれる。開始日 > 終了日は0件 |
| 1-5 | `timestamp` の列を日付で絞る | `created_at <= DATE '2026-11-20'` は0件（当日 09:00・13:30 の2行が落ちる）。`< 2026-11-21` なら2件 |
| 1-6 | 入力を SQL の文字列につなぐ | `x' OR '1'='1' --` を入れると、`status = 'DONE'` の条件が効かず12件。バインドすれば0件 |
| 1-7・1-7b | `(:status IS NULL OR status = :status)` に型を指定しない null | Spring がパラメーターの型を問い合わせ、PostgreSQL が `could not determine data type of parameter $1`。トランザクションの外では `BadSqlGrammarException`、中では最初の失敗でトランザクションが中断し、`25P02`（`UncategorizedSQLException`） |
| 1-8 | 同じ形で、`addValue("status", null, Types.VARCHAR)` | 12件。`PLANNED` を渡すと7件 |
| 2-1 | `LIKE` のエスケープ | エスケープしないと `_`・`%` で12件すべて、`\` で0件。エスケープすると `_` は id 2、`%` は id 5、`\` は id 7 だけ。`鈴木_` は、しないと2件（`_` が任意の1文字）、すると1件 |
| 3-1 | ページング（5件ずつ） | 1〜3ページは 5・5・2件。4ページ（範囲外）は0件で、総件数は12のまま |
| 3-2 | `count(*) OVER ()` で総件数を一緒に取る | 3ページは各行に12。4ページは行がないので、総件数もわからない |
| 4-1 | `ORDER BY` のない `SELECT … LIMIT 5` | id=1 を UPDATE すると `[2, 3, 4, 5, 6]` になる（4回とも）。UPDATE の前は、全部のテストを流したときは `[2, 1, 3, 4, 5]`、`PitfallTest` だけのときは `[1, 2, 3, 4, 5]`（`log/order-summary.log`） |
| 4-2 | 並びのキーが一意でない（`ORDER BY review_date`、1件ずつ） | 1ページ目を読み、id=1 を UPDATE してから2ページ目を読むと、どちらも id 1（4回とも）。`ORDER BY review_date, id` なら 1 と 2 |

### `@Sql` のスクリプトの文字コード

最初は `@Sql("data.sql")` だけで流したところ、日本語の審査員名が `'螻ｱ逕ｰ荳?驛?'` のように化けて入り、日本語の検索が0件になりました。テストを動かす JVM（surefire が起動する JVM）の既定の文字コードが `windows-31j`（`file.encoding=MS932`）だったためです（`[env]` の行）。`@Sql(scripts = "data.sql", config = @SqlConfig(encoding = "UTF-8"))` で直しました。`MAVEN_OPTS` の `-Dfile.encoding=UTF-8` は Maven 自身の JVM にしか効かず、テストの JVM には渡りません。

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | 17.0.20.1（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0 |
| ライブラリ | Spring Framework 5.3.20、PostgreSQL JDBC ドライバ 42.7.14（11/16・11/24 と同じ版）、JUnit 5.10.2 |
| データベース | `study-postgres`（`postgres:14.2`、PostgreSQL 14.2）。ホストの `127.0.0.1:55432`。`standard_conforming_strings` は `on`、`server_encoding` は `UTF8`（`log/environment.log`） |
