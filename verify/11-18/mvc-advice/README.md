# verify/11-18/mvc-advice

`11-18_午前_座学資料_例外処理とInterceptor・Filter.md` と `11-18_午後_座学資料_リクエストの流れ.md` の記述を確かめるプロジェクトです。

- 構成：11/17 の `mvc-api` と同じく、Boot を使わない WAR です（`@EnableWebMvc` と `AbstractAnnotationConfigDispatcherServletInitializer`）。
- 追加したもの：
  - `@RestControllerAdvice` を2つ
  - `HandlerInterceptor` を2つ
  - Servlet Filter を3つ
  - CORS の設定
- 確かめ方：
  - テストでは MockMvc（`@SpringJUnitWebConfig`）を使いました。Filter は `AppInitializer#getServletFilters` と同じ順番で MockMvc に入れています。
  - 同じリクエストを、Docker の `study-tomcat` に配備して curl でも確かめました。**MockMvc と Tomcat で結果が違った点があります**（後述）。
- 題材：「審査予定」（`/review-schedules`）です。11/18 の演習の申請 API とは別にしています。
- 記録の方法：
  - 呼び出し順は `CallLog`（標準出力に `[trace] …` と出し、テストでは一覧も取る）で記録しました。
  - 現場のログライブラリ（Logback・Log4j 2 など）が分かっていないため、ログライブラリは使っていません。
- DB：使っていません。

## 構成

| パッケージ | クラス | 役割 |
| --- | --- | --- |
| `com.example.permit.config` | `AppInitializer` | `getServletFilters()` で Filter を3つ登録します（`TraceFilter` → `CharacterEncodingFilter("UTF-8", true)` → `FailingFilter` の順）。<br>`onStartup` で、`DispatcherServlet` のロガーを JUL の `FINE` にします（Tomcat の `conf/logging.properties` は変えていません） |
| | `WebConfig` | 次の2つを設定します。<br>・`addInterceptors`：A は全パス、B は `/demo/**`・`/review-schedules/**` だけ<br>・`addCorsMappings`：`/review-schedules/**` に `http://localhost:8081` の `GET`・`POST` だけを許可 |
| `com.example.permit.trace` | `CallLog` | 呼び出し順の記録 |
| | `TraceFilter` | `chain.doFilter` の前後を記録します |
| | `FailingFilter` | パスが `/filter-error` で終わるときだけ、`DispatcherServlet` より前で例外を投げます |
| | `TraceInterceptor` | 3つのメソッドを記録します。<br>・B は、ヘッダー `X-Fail: pre` で `preHandle` から例外を投げ、`X-Stop: true` で 403 にして `false` を返します<br>・A は、`postHandle` でヘッダー `X-Post-Handle` を足そうとします |
| `com.example.permit.schedule` | `ReviewerUnavailableException` | 業務例外（審査担当者が不在） |
| `…schedule.web` | `ScheduleAdvice` | `@RestControllerAdvice(basePackages = "…schedule.web")`、`@Order(1)`。業務例外を 409 の JSON にします。スタックトレースを `[stack:handler]` として出します |
| | `GlobalAdvice` | `@RestControllerAdvice(basePackages = "…schedule.web")`、`@Order(2)`、`ResponseEntityExceptionHandler` を継承しています。次の3つを持ちます。<br>・`handleMethodArgumentNotValid`：入力エラーを 400 の JSON にする<br>・`handleExceptionInternal`：記録だけして、本文は親クラスのまま<br>・`@ExceptionHandler(Exception.class)`：500 の JSON にする |
| | `DemoController` | 例外の種類ごとのメソッド。`/demo/trace` は、Controller までのスタックトレースを `[stack:controller]` として出します |
| | `LocalHandlerController` | 比較用。Controller の中に `@ExceptionHandler(Exception.class)` を持ちます |
| | `ReviewScheduleController` | 登録（`@Valid`）と詳細 |
| | `LegacyCountController` | 比較用。日本語の文字列を、`produces` なし・`produces = "text/plain;charset=UTF-8"` の2通りで返します |
| `com.example.permit.plain.web` | `PlainController` | 比較用。アドバイスの `basePackages` の**外**です。`@ResponseStatus(code = LOCKED, reason = "schedule is locked")` の例外と、想定外の例外を投げます |
| `com.example.permit.verify`（test） | `EagerCatchAllAdvice` | 比較用。`@Order(0)` で `Exception` を拾うアドバイス（`AdviceOrderTest` だけで登録） |
| | `Mvc`、`Show` | MockMvc の組み立てと、応答の表示 |

## 確かめたこと（MockMvc）

`mvn test` の結果です（26件。ログは `log/mvn-test.log`）。`[calls]` の行が呼び出し順です。

### 例外の種類ごとに、どこが拾うか

| リクエスト | 応答 | 拾ったところ |
| --- | --- | --- |
| `GET /demo/unavailable`（業務例外） | 409、`{"code":"REVIEWER_UNAVAILABLE","reviewer":"sato"}` | `ScheduleAdvice.handleUnavailable` |
| `GET /demo/wrapped`（業務例外を `IllegalStateException` で包んだ） | 409（同じ本文） | `ScheduleAdvice.handleUnavailable`。**原因（cause）の型で一致しました**。`resolvedException` は包んだ側の `IllegalStateException` |
| `GET /demo/unexpected`（`IllegalArgumentException`） | 500、`{"code":"UNEXPECTED"}` | `GlobalAdvice.handleUnexpected` |
| `GET /local/unavailable`（Controller の中に `@ExceptionHandler(Exception.class)`） | 500、`{"handledBy":"LocalHandlerController"}` | `LocalHandlerController.handleAny`。**業務例外の専用ハンドラー（`ScheduleAdvice`）より、Controller の中の `Exception` 用が先でした** |
| 入力エラー（`@Valid`） | 400、`{"code":"INVALID_INPUT","errors":[{"code":"Pattern","field":"receiptNo"},{"code":"NotNull","field":"reviewDate"},{"code":"NotBlank","field":"reviewer"}]}` | `GlobalAdvice.handleMethodArgumentNotValid` |
| `GET /review-schedules/abc`（型変換の失敗） | 400、本文なし | `GlobalAdvice.handleExceptionInternal`（`MethodArgumentTypeMismatchException`）。**`handleUnexpected`（`Exception` 用）ではありませんでした** |
| 壊れた JSON | 400、本文なし | `GlobalAdvice.handleExceptionInternal`（`HttpMessageNotReadableException`） |
| `GET /no-such` | 404 | どのアドバイスも通らず、Interceptor も呼ばれません |
| `GET /plain/locked`（`@ResponseStatus`、`basePackages` の外） | 423、`sendError` のメッセージ `schedule is locked` | `ResponseStatusExceptionResolver` |
| `GET /plain/unexpected`（`basePackages` の外） | `mvc.perform` が例外を投げた：`NestedServletException`（原因は `IllegalArgumentException`） | どのリゾルバーも拾わない |
| `GET /demo/ok` + `X-Fail: pre`（`preHandle` で例外） | 500、`{"code":"UNEXPECTED"}` | `GlobalAdvice.handleUnexpected`。**Interceptor の例外も `@ExceptionHandler` が拾いました** |
| `GET /demo/filter-error`（Filter で例外） | `mvc.perform` が `IllegalStateException: thrown in FailingFilter` を投げた | Spring の例外処理は通らない |
| `AdviceOrderTest`：`@Order(0)` の `EagerCatchAllAdvice`（`Exception` 用）を足して `GET /demo/unavailable` | 500、`{"handledBy":"EagerCatchAllAdvice"}` | `EagerCatchAllAdvice`。**順番が先のアドバイスの `Exception` 用が、後のアドバイスの業務例外の専用ハンドラーより優先されました** |

### 呼び出し順

`[calls]` の行をそのまま載せます（`filter:` は `TraceFilter`、`A.`・`B.` は Interceptor です）。

```
正常       filter:before | A.preHandle | B.preHandle | controller:ok | B.postHandle committed=true | A.postHandle committed=true | B.afterCompletion ex=null | A.afterCompletion ex=null | filter:after status=200
業務例外   filter:before | A.preHandle | B.preHandle | controller:unavailable | handler:ScheduleAdvice.handleUnavailable | B.afterCompletion ex=null | A.afterCompletion ex=null | filter:after status=409
拾われない filter:before | A.preHandle | controller:plain-unexpected | A.afterCompletion ex=java.lang.IllegalArgumentException | filter:after exception=org.springframework.web.util.NestedServletException
false      filter:before | A.preHandle | B.preHandle | A.afterCompletion ex=null | filter:after status=403
preHandle で例外  filter:before | A.preHandle | B.preHandle | handler:GlobalAdvice.handleUnexpected IllegalStateException | A.afterCompletion ex=null | filter:after status=500
Filter で例外     filter:before | failingFilter:throw | filter:after exception=java.lang.IllegalStateException
```

（`/plain/**` には B が掛からないので、A だけです。）

- 例外が起きると `postHandle` は呼ばれません。
- 例外をリゾルバーが処理したときの `afterCompletion` の `ex` は `null`、処理しなかったときは元の例外でした。
- `preHandle` が `false` を返したり例外を投げたりした Interceptor（B）の `afterCompletion` は呼ばれず、その前の A だけが呼ばれました。
- `@ResponseBody` の `postHandle` の時点で、`response.isCommitted()` は `true` でした。

### CORS と文字コード

| リクエスト | 応答 | 呼び出し順 |
| --- | --- | --- |
| `OPTIONS /review-schedules/1`、`Origin: http://localhost:8081`、`Access-Control-Request-Method: GET` | 200、`Access-Control-Allow-Origin: http://localhost:8081`、`Access-Control-Allow-Methods: GET,POST` | A・B の `preHandle` が呼ばれ、ハンドラーは `PreFlightHandler` でした。`postHandle` の時点で `committed=false` |
| 同じで `Origin: http://evil.example` | 403、本文 `Invalid CORS request` | 同上（Interceptor は呼ばれる） |
| 同じで `Access-Control-Request-Method: DELETE` | 403、`Invalid CORS request` | 同上 |
| `GET /review-schedules/1`、`Origin: http://evil.example`（実際のリクエスト） | 403、`Invalid CORS request` | **A・B の `preHandle` は呼ばれませんでした**（`filter:before` → `filter:after status=403`） |
| `GET /demo/ok`、`Origin: http://localhost:8081`（CORS の設定がないパス） | 200。`Access-Control-Allow-Origin` は付かない（`Vary: Origin, Access-Control-Request-Method, Access-Control-Request-Headers` だけ付く） | 通常どおり |
| `GET /legacy/count-ja`（`CharacterEncodingFilter("UTF-8", true)` あり） | `text/plain;charset=ISO-8859-1`、バイト列 `3f 3f 3d 33`（`??=3`）。**11/17 と同じで、直りませんでした** | |
| `GET /legacy/count-ja-utf8`（`produces = "text/plain;charset=UTF-8"`） | `text/plain;charset=UTF-8`、バイト列 `e4 bb b6 e6 95 b0 3d 33`（`件数=3`） | |

## 確かめたこと（Tomcat 9 + curl）

Tomcat の版は 9.0.124、JVM は 17.0.21.1+2 です（`log/tomcat.log`）。リクエストごとの Tomcat の出力を、`log/tomcat-per-request.log` に分けて保存しました（`[stack:…]` の行は除いています）。

| リクエスト | 結果（`log/curl.log`） |
| --- | --- |
| 業務例外、包まれた業務例外、想定外の例外、Controller の中の `@ExceptionHandler`、入力エラー、`preHandle` で例外 | MockMvc と同じステータスと本文（JSON） |
| 型変換の失敗 | 400。本文も `Content-Type` もなし（`handleExceptionInternal` は本文 `null` のまま） |
| マッピングなし、`@ResponseStatus`、拾われない例外、Filter で例外 | 404・423・500・500 で、いずれも Tomcat の HTML エラーページ。HTML の `Message` は次のとおりです。<br>・`@ResponseStatus`：`schedule is locked`<br>・拾われない例外：`Request processing failed; nested exception is java.lang.IllegalArgumentException: unexpected in plain`<br>・Filter で例外：`thrown in FailingFilter` |
| `preHandle` が `false` | 403、本文なし |
| CORS（3通り） | MockMvc と同じ |
| 日本語の文字列 | `charset=ISO-8859-1`、`3f 3f 3d 33`。`produces` で UTF-8 を指定したほうは `e4 bb b6 e6 95 b0 3d 33`（`log/count-ja-bytes.log`） |

呼び出し順（`[trace]` の行）は、上の表のすべてのリクエストで MockMvc と同じでした。

### MockMvc と Tomcat で違ったこと

| 項目 | MockMvc | Tomcat |
| --- | --- | --- |
| `@ResponseBody` のメソッドで、`postHandle` から足したヘッダー `X-Post-Handle` | 応答に**付いた** | 応答に**付かなかった** |

- どちらも、`postHandle` の時点で `isCommitted()` は `true` でした。
- Tomcat の `Response#setHeader` は、コミット済みなら何もしません。MockMvc の `MockHttpServletResponse#setHeader` は、コミット済みかを見ません。
- プリフライト（`committed=false`）では、Tomcat でも付きました。

### ログに出たもの・出なかったもの

- `DispatcherServlet` の debug ログ（JUL の `FINE`）：
  - 各リクエストで、開始時の `GET "/advice/demo/ok", parameters={}` と、終了時の `Completed 200 OK` などが出ました。
  - 拾われない例外では、`Failed to complete request: java.lang.IllegalArgumentException: unexpected in plain` が出ました。
- 拾われない例外と Filter の例外のスタックトレースは、コンソール（`docker logs`）ではなく、`logs/localhost.<日付>.log` に `SEVERE … StandardWrapperValve.invoke Servlet.service() for servlet [dispatcher] … threw exception` として出ました（`log/tomcat-localhost.log`）。
- **アドバイスが処理した例外（業務例外・想定外の例外・型変換の失敗など）は、どのログにも記録されませんでした**。11/17 では、型変換の失敗が `DefaultHandlerExceptionResolver` の WARNING（`Resolved [...]`）として出ていました。今回はそれも出ていません。
- マッピングなしは、11/17 と同じ `No mapping for GET /advice/no-such`（WARNING）でした。

### スタックトレース（午後の資料用）

次の3つです。

- Tomcat：`log/tomcat.log` の `[stack:controller]`（`GET /demo/trace`、52行）と `[stack:handler]`（`GET /demo/unavailable`、`GET /demo/wrapped`、各55行）
- MockMvc：`log/mvn-test.log` の `[stack:controller]`（`CallOrderTest#MockMvcでのスタックトレース`、104行）。Filter の間は Tomcat の `ApplicationFilterChain` ではなく `MockFilterChain`、`DispatcherServlet` は `TestDispatcherServlet` でした

## `mvn dependency:sources`（午後の資料用）

```bash
mvn -B -Dmaven.repo.local=<空の一時ディレクトリ> dependency:sources -DincludeArtifactIds=spring-webmvc
```

- 結果：`Downloaded from central: …/spring-webmvc/5.3.20/spring-webmvc-5.3.20-sources.jar (838 kB …)` と出ました（`log/mvn-dependency-sources.log`）。
- 一時ディレクトリを使った理由：手元の `~/.m2` には、11/13 の時点で `spring-webmvc-5.3.20-sources.jar` がすでにありました。それでは「ダウンロードされること」が確かめられないので、空のローカルリポジトリで実行しました。`~/.m2` は変更していません。
- プラグインの版：`pom.xml` で版を指定していないため、Maven が最新版の `maven-dependency-plugin` 3.11.0 を取得して使いました。

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                   # → log/mvn-test.log（26件）

mvn -B package -DskipTests    # → target/advice.war
export MSYS_NO_PATHCONV=1
docker start study-tomcat     # 11/13 で作ったコンテナ（tomcat:9.0-jdk17-temurin）
docker exec study-tomcat mkdir -p /opt/wars /usr/local/tomcat/conf/Catalina/localhost
docker cp target/advice.war study-tomcat:/opt/wars/advice.war
docker cp tomcat/advice.xml study-tomcat:/usr/local/tomcat/conf/Catalina/localhost/advice.xml
curl -s -i http://localhost:8080/advice/demo/unavailable     # ほかのリクエストも含めて → log/curl.log
docker logs --since <起動時刻> study-tomcat                    # → log/tomcat.log
docker cp study-tomcat:/usr/local/tomcat/logs/localhost.<日付>.log -   # → log/tomcat-localhost.log（今回の起動分だけ）
docker stop study-tomcat
```

## 実測で気づいたこと

- 最初は、`AppInitializer` で `DispatcherServlet` のロガーに `ConsoleHandler` を足していました。そのため、debug ログが2行ずつ出ました。
  - 原因：Tomcat の `conf/logging.properties` で、ルートロガーにもともと `java.util.logging.ConsoleHandler`（`level = ALL`）が付いているためです。
  - 対処：ロガーのレベルを `FINE` にするだけに直して、配備し直しました。
- `CharacterEncodingFilter` で直ると予想していた `??=3` は、直りませんでした。直ったのは `produces` で charset を指定したときです。理由は資料（午前4節）に書きました。

## 依存関係と環境

依存関係は 11/17 の `mvc-api` と同じです（比較用のプロファイルだけ外しました）。

| 項目 | 値 | 版の根拠 |
| --- | --- | --- |
| `spring-webmvc`、`spring-test` | 5.3.20（`spring-framework-bom`） | 現場と同じ |
| `javax.servlet-api` | 4.0.1（`provided`） | 指示書 |
| `jackson-databind`、`jackson-datatype-jsr310` | 2.12.6（`jackson-bom`） | 11/17 と同じ（Spring 5.3.20 の [build.gradle L30](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L30)） |
| `hibernate-validator` | 6.2.3.Final | 11/17 と同じ（[build.gradle L127](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L127)） |
| `org.glassfish:jakarta.el` | 3.0.4（`provided`） | 11/17 と同じ（テストでだけ使う） |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 現場と同じ |
| `maven-dependency-plugin` | 3.11.0 | 版を指定せずに `dependency:sources` を実行したときに、Maven が取得した版（依存関係ではなく、コマンドで1回使っただけ） |
| JDK | Temurin 17.0.20.1（テスト）、17.0.21.1+2（`study-tomcat`） | |
| Maven | 3.10.0 | |
| Tomcat | 9.0.124（`tomcat:9.0-jdk17-temurin`） | 11/13 と同じイメージ |
