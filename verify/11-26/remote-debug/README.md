# verify/11-26/remote-debug

11/26 の座学資料（[11-26_座学資料_不具合調査とリモートデバッグ.md](../../../materials/11-26_座学資料_不具合調査とリモートデバッグ.md)）で使った実測です。`study-tomcat`（`tomcat:9.0-jdk17-temurin`）を、JDWP の起動オプションを変えて3回作り直し、次のことを確かめました。

- スケジュールにある Tomcat Wiki の書き方（`-Xdebug -Xrunjdwp:transport=dt_socket,address=8000,server=y,suspend=n`）が JDK 17 でそのまま通るか。ホストからデバッガで接続できるか
- `-agentlib:jdwp` で待ち受けるアドレスを `*:8000` にした場合と、`catalina.sh jpda run` に `JPDA_ADDRESS=*:8000` を渡した場合
- ホスト（Windows）の `jdb` で接続し、ブレークポイントで止めて、スタックとローカル変数を見られるか
- Spring の起動時の Bean のエラー3種類が、Tomcat のどのログに、どんな `Caused by:` の連鎖で出るか

## 構成

| パス | 内容 |
| --- | --- |
| `src/main/java/.../config` | `AppInitializer`（11/13 と同じ）、`RootConfig`（`service` をスキャンし、`Clock` の Bean を1つ定義）、`WebConfig`（`web` をスキャン）、`StartupFailureConfig`（プロファイルごとに起動エラーを1つ起こす） |
| `src/main/java/.../service` | `ReviewScheduleService`（jdb で止める題材。`describe(id, daysAhead)`）、`MailGateway`（実装なし）、`ReviewNotifier`、`ReviewLimitChecker`（設定値が `null` ならコンストラクタで `IllegalStateException`） |
| `src/main/java/.../web` | `ReviewScheduleController`（`GET /review-schedules/{id}?days=N`） |
| `src/test/java/.../StartupFailureTest` | プロファイルごとの起動エラーの型（外側といちばん内側）を、Tomcat に置く前に確かめる（5件） |
| `tomcat/debug.xml` | `/debug`：プロファイルなし（正常に動く） |
| `tomcat/debug-missing.xml`・`debug-duplicate.xml`・`debug-ctor.xml` | 同じ WAR を、`spring.profiles.active` だけ変えて置く Context（11/13 と同じやり方） |

| プロファイル | 起こすエラー |
| --- | --- |
| `missing-bean` | `ReviewNotifier` が `MailGateway` を要求するが、`MailGateway` の Bean がない |
| `duplicate-bean` | `Clock` の Bean が2つ（`clock`・`utcClock`）になり、`ReviewScheduleService` のコンストラクタの引数（`reviewClock`）にどちらを渡すか決まらない |
| `ctor-throws` | `ReviewLimitChecker` を設定値 `null` で作り、コンストラクタが例外を投げる |

## 使ったコンテナ

`study-tomcat` を削除して、次の3つの形で順に作り直しました（計画の承認済み）。最後は 3 の形で残しています（`log/cleanup.log`）。3 は Git Bash から作ったあと、資料に載せるコマンドを確かめるために PowerShell 7 からもう一度作り直し、同じ結果になりました（`log/jdwp-3-catalina-jpda.log` の10）。

| 回 | ログ | 起動のしかた |
| --- | --- | --- |
| 1 | `log/jdwp-1-wiki.log` | `-e JAVA_OPTS="-Xdebug -Xrunjdwp:transport=dt_socket,address=8000,server=y,suspend=n"` |
| 2 | `log/jdwp-2-agentlib.log` | `-e JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:8000"` |
| 3 | `log/jdwp-3-catalina-jpda.log` | `-e JPDA_ADDRESS="*:8000"` と、コマンドを `catalina.sh jpda run` にする |

3回とも共通で、`-p 127.0.0.1:8080:8080 -p 127.0.0.1:8000:8000` でホストの loopback にだけ公開し、`target/` を `/opt/wars` に読み取り専用でマウントしました。11/22 の時点の `study-tomcat` は `0.0.0.0:8080` で公開されていましたが（`log/jdwp-1-wiki.log` の0）、作り直しで `127.0.0.1` だけになりました。

再現するときは、先に `.\mvn17.cmd package` などで `target/debug.war` を作ってから、`docker run` の `-v` に `target` の絶対パスを渡します。Git Bash から実行するときは `MSYS_NO_PATHCONV=1` を付けます（11/22）。

## 確かめたことと結果

### JDWP の書き方（`log/jdwp-*.log`）

| | 1：Wiki の書き方 | 2：`-agentlib`・`*:8000` | 3：`jpda run`・`JPDA_ADDRESS=*:8000` |
| --- | --- | --- | --- |
| JDK 17（17.0.21.1）で起動したか | 起動した。`-Xdebug` について警告は出なかった | 起動した | 起動した。JVM の引数は `-agentlib:jdwp=transport=dt_socket,address=*:8000,server=y,suspend=n`（catalina.sh が組み立てた） |
| `Listening for transport dt_socket at address: 8000` | 出た | 出た | 出た |
| コンテナの中で待ち受けたアドレス（`/proc/net/tcp`） | **`127.0.0.1:8000`（tcp）** | `[::]:8000`（tcp6。IPv4 も受ける） | `[::]:8000`（tcp6） |
| ホストの `jdb -attach 127.0.0.1:8000` | `shmemBase_attach failed`（共有メモリで接続しようとした） | 同じ | （試していない） |
| ホストの `jdb -connect com.sun.jdi.SocketAttach:hostname=127.0.0.1,port=8000` | **`handshake failed - connection prematurally closed`** | 接続できた。`threads` でスレッドの一覧が出た | 接続できた |
| コンテナの中の `jdb -attach 8000`（Linux） | 接続できた | ― | ― |
| `jdb` の `quit` のあと Tomcat は動いているか | 動いていた（200） | 動いていた（200） | 動いていた（200） |

- 1 では、JVM がコンテナの中の `127.0.0.1` でだけ待ち受けていました。ホストからの接続は handshake の途中で切れ、コンテナの中からの接続はできました。`address` にホスト名を書かないと loopback だけで待ち受けることは、JDK 17 の JPDA のドキュメントにあります（[Connection and Invocation Details「Examples」](https://docs.oracle.com/en/java/javase/17/docs/specs/jpda/conninv.html#examples)の `address=8000` の説明「at the loopback address only」）。
- ホストの `jdb -attach` が共有メモリになるのは、Windows の JDK には共有メモリの転送（`dt_shmem`）があり、`jdb` の `-attach` はそれがあれば共有メモリを使う作りだからです（[TTY.java L964-987](https://github.com/openjdk/jdk17u/blob/jdk-17.0.20.1-ga/src/jdk.jdi/share/classes/com/sun/tools/example/debug/tty/TTY.java#L964-L987)、`supportsSharedMemory()` は L840-851）。
- `shmemBase_attach failed:` のあとは、Windows のエラーメッセージが文字化けして読めませんでした（`-J-Dsun.stderr.encoding=MS932` を付けても同じ）。
- ホスト名を `localhost` にしても、ホストの `jdb`・`curl` は接続できました。Windows の `localhost` は `::1` と `127.0.0.1` の2つに解決されます（`log/jdwp-3-catalina-jpda.log` の8・9）。
- ホストの `jdb` の出力は CP932 なので、`iconv -f CP932 -t UTF-8` で変換してログに残しました。

### jdb でブレークポイント（`log/jdwp-3-catalina-jpda.log` の5〜7）

`stop at com.example.permit.service.ReviewScheduleService:26` を置いて、別に `curl "http://127.0.0.1:8080/debug/review-schedules/7?days=12"` を呼びました。

| コマンド | 結果 |
| --- | --- |
| （ヒット） | `ヒットしたブレークポイント: "スレッド=http-nio-8080-exec-1", com.example.permit.service.ReviewScheduleService.describe()、行=26` |
| `where` | 41段のスタック。[1] `ReviewScheduleService.describe`、[2] `ReviewScheduleController.describe`、[3]〜[6] リフレクション、[7]〜[19] Spring MVC と `HttpServlet`、[20] 以降 Tomcat |
| `locals` | メソッド引数 `id = 7`、`daysAhead = 12`。ローカル変数 `today`・`reviewDate`・`dayOfWeek` はオブジェクトの id だけ、`weekend = false`、`label = "schedule 7: 2026-12-07 MONDAY"` |
| `print reviewDate.getDayOfWeek()` | `"MONDAY"` |
| `cont` | 再開。`curl` は呼んでから9秒後に `200` で返った（止まっている間は応答が返らない） |
| `clear …:26` → `quit` | ブレークポイントを外して切断。Tomcat は動き続けた |

### 起動時の Bean のエラー（`log/startup-errors.log`）

3つの Context はどれも配備に失敗し、`/debug-missing` などは 404 になりました（2）。`/debug` は 200 のままでした。

| Context | 外側の例外（`SEVERE … Context initialization failed` の次の行） | `Caused by:`（上から順に） |
| --- | --- | --- |
| `/debug-duplicate` | `UnsatisfiedDependencyException: Error creating bean with name 'reviewScheduleService' … constructor parameter 0` | `NoUniqueBeanDefinitionException: … expected single matching bean but found 2: utcClock,clock` |
| `/debug-ctor` | `BeanCreationException: Error creating bean with name 'reviewLimitChecker' … Bean instantiation via factory method failed` | `BeanInstantiationException: … Factory method 'reviewLimitChecker' threw exception` → `IllegalStateException: review.max-days is not set`（その下の1行目が `ReviewLimitChecker.<init>(ReviewLimitChecker.java:10)`） |
| `/debug-missing` | `UnsatisfiedDependencyException: Error creating bean with name 'reviewNotifier' … method 'reviewNotifier' parameter 0` | `NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.permit.service.MailGateway' available` |

ログの出る場所は次のとおりでした。

| 場所 | 何が出たか |
| --- | --- |
| `docker logs`（コンソール） | Spring の `WARNING … Exception encountered during context initialization`、`SEVERE … ContextLoader … Context initialization failed` と例外の全体、Tomcat の `SEVERE … One or more listeners failed to start. Full details will be found in the appropriate container log file` と `Context [/debug-…] startup failed due to previous errors` |
| コンテナの中の `logs/localhost.<日付>.log` | Tomcat の `SEVERE … StandardContext.listenerStart Exception sending context initialized event to listener instance of class [org.springframework.web.context.ContextLoaderListener]` と、同じ例外の全体 |

`localhost.<日付>.log` が `docker logs` に出ないのは、`conf/logging.properties` で、`[Catalina].[localhost]` のロガーの出力先がファイル（`2localhost`）だけになっているからです（4b。[Tomcat 9.0.124 の conf/logging.properties L60](https://github.com/apache/tomcat/blob/9.0.124/conf/logging.properties#L60)）。今回は Spring も同じ例外を `ContextLoader` のロガーでコンソールに出したので、`docker logs` だけで原因まで読めました。

配備の順番は、置いた順番やファイル名の順番ではなく、`duplicate` → `ctor` → `missing` でした。

## 実行環境

| 項目 | 内容 |
| --- | --- |
| ホスト | Windows 11、Git Bash。ホストの `jdb` は JDK 17.0.20.1（`C:\pleiades\2026-09\java\17`） |
| コンテナ | `tomcat:9.0-jdk17-temurin`（Tomcat 9.0.124、JVM 17.0.21.1+2 Eclipse Adoptium）。Docker Desktop（WSL2） |
| ビルド | Maven 3.10.0、maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1、maven-war-plugin 3.5.1（11/13 と同じ） |
| 依存関係 | Spring 5.3.20（`spring-webmvc`、`spring-test`）、`javax.servlet-api` 4.0.1（provided）、JUnit 5.10.2（11/13 と同じ） |
| `mvn test` | 5件すべて成功（`log/mvn-test.log`） |
