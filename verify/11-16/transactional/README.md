# verify/11-16/transactional

`11-16_午後_座学資料_Transactional.md` の記述を確かめるプロジェクト。Boot は使わず、`@EnableTransactionManagement` と `DataSourceTransactionManager` で、Docker の `study-postgres`（PostgreSQL 14.2）に対して確かめる。

題材は「通知の送信記録」テーブル `study_notice_log`。11/24 の演習（申請の更新と審査履歴）とは別にしている。

## 構成

| パッケージ | クラス | 役割 |
| --- | --- | --- |
| `com.example.permit.notice` | `NoticeLogService` / `NoticeLogServiceImpl` | インターフェースのある Service。1行書いてから例外を投げるメソッドなど |
| | `NoticeArchive` | インターフェースのない Service。`public` と package-private の `@Transactional` メソッド |
| | `TxProbe` | メソッドの中で `TransactionSynchronizationManager.isActualTransactionActive()` を記録する（実測用） |
| `com.example.permit.verify`（test） | `TxConfigs` | DataSource・`JdbcTemplate`・`DataSourceTransactionManager` と、実測用の設定クラス |
| | `Db` | テーブルの作成・空にする・行の取得 |

## 確かめたこと

| テスト | 確かめたこと | 結果（DB に残った行） |
| --- | --- | --- |
| `TxProxyKindTest#既定では…` | 既定の Bean のクラス | `NoticeLogService` は `jdk.proxy2.$Proxy25`、`NoticeArchive` は `NoticeArchive$$EnhancerBySpringCGLIB$$d21f922e` |
| `TxProxyKindTest#proxyTargetClassをtrueに…` | `proxyTargetClass = true` | `NoticeLogServiceImpl$$EnhancerBySpringCGLIB$$4ea93583` |
| `RollbackTest#非検査例外なら…` | `IllegalStateException` | `[]`。ログは `Initiating transaction rollback` |
| `RollbackTest#検査例外では…` | `NoticeSendException`（検査例外） | `[R-0002]`。ログは `Initiating transaction commit` |
| `RollbackTest#rollbackForを指定すれば…` | `rollbackFor = NoticeSendException.class` | `[]` |
| `RollbackTest#プロキシ経由なら…` | `recordAllOrNothing(["R-0004", "BAD"])` を外から呼ぶ | `[]` |
| `RollbackTest#自己呼び出しでは…` | `importAll` の中の `this.recordAllOrNothing(...)` | `[R-0005]`。`TxProbe` は `importAll:tx=false, recordAllOrNothing:tx=false`。トランザクションのログは出ない |
| `NonPublicMethodTest#publicのメソッドなら…` | `NoticeArchive#archiveThenFail`（CGLIB） | `[]` |
| `NonPublicMethodTest#publicでないメソッドの…` | package-private の `@Transactional` メソッド | `[R-0012]`。`tx=false`。エラーも警告も出ない |
| `HierarchyTxTest#子で二重にスキャンした…` | 親に `@EnableTransactionManagement`、子で同じパッケージをスキャン | 子で注入されたのは `NoticeLogServiceImpl`（プロキシでない）で、行が残った（`[R-0021]`）。親の Bean（`jdk.proxy2.$Proxy25`）はロールバックした |

`$Proxy` の番号と `$$EnhancerBySpringCGLIB$$` の後ろの値は、実行ごとに変わる。トランザクションのログ（`DataSourceTransactionManager` の debug。JUL の FINE で、日本語ロケールでは「普通:」と表示される）は `log/mvn-test.log` にある。

## study-postgres

```bash
docker pull postgres:14.2   # sha256:9dbc24674f25eb449df11179ed3717c47348fb3aa985ae14b3936d54c2c09dde（2022-05-11）

# パスワードはランダムに作り、リポジトリの外に置く（値は表示しない）
umask 077 && openssl rand -hex 24 > ~/claude-backup/study-postgres.pw
docker run -d --name study-postgres \
  -e POSTGRES_PASSWORD="$(cat ~/claude-backup/study-postgres.pw)" -e POSTGRES_DB=study \
  -p 127.0.0.1:55432:5432 postgres:14.2
```

- `127.0.0.1` だけに公開している。ほかのコンテナが使っている 15432・15433 を避けて 55432 にした。
- テーブル `study_notice_log` は、テストの `Db.reset` が作る（`create table if not exists`）。

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
export STUDY_PG_PASSWORD="$(cat ~/claude-backup/study-postgres.pw)"
mvn -B test        # → log/mvn-test.log（10件）
unset STUDY_PG_PASSWORD
```

`STUDY_PG_PASSWORD` が未設定なら、すべてのテストがスキップになる（`Db.assumeConfigured`）。ログにパスワードが含まれていないことは、実行後に `grep -c` で 0 件であることを確かめた。

## 依存関係と環境

| 項目 | 値 | 版の根拠 |
| --- | --- | --- |
| `spring-context`、`spring-jdbc` | 5.3.20（`spring-framework-bom`） | 現場と同じ。`spring-jdbc` が `spring-tx` を含む。DataSource は `DriverManagerDataSource` を使い、コネクションプールは入れていない |
| `org.postgresql:postgresql` | 42.7.14 | Spring 5.3.20 のビルドには版の指定がない。現場の版は【未確認】。リリースから2週間以上たった 42.7 系の最新（Maven Central の公開日 2026-10-07）を選んだ |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 現場と同じ |
| DB | PostgreSQL 14.2（`postgres:14.2`、`study-postgres`） | 現場と同じパッチバージョン |
| JDK / Maven | Temurin 17.0.20.1 / 3.10.0 | |
| 実行日 | 2026-11-24 | |

`target/surefire-reports/*.dumpstream` に `Boot Manifest-JAR contains absolute paths in classpath` という surefire の注意が出るが、テストの結果には関係しない。
