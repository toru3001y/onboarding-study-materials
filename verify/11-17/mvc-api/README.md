# verify/11-17/mvc-api

`11-17_午前_座学資料_SpringMVC.md` と `11-17_午後_座学資料_JSONと入力チェック.md` の記述を確かめるプロジェクトです。

- 構成：Boot は使っていません。`@EnableWebMvc` と `AbstractAnnotationConfigDispatcherServletInitializer` で組んだ WAR です（11/13 の `context-hierarchy` と同じ形）。
- 確かめ方：テストでは MockMvc（`@SpringJUnitWebConfig`）を使いました。代表的なリクエストは、Docker の `study-tomcat` に配備して curl でも確かめました。
- 題材：「審査予定」（`/review-schedules`）です。11/17 の演習の申請 API とは別にしています。
- DB：使っていません。データはメモリに保持しています。

## 構成

| パッケージ | クラス | 役割 |
| --- | --- | --- |
| `com.example.permit.config` | `AppInitializer`、`RootConfig`、`WebConfig` | Root に Service、Servlet に Controller を登録します。`WebConfig` は `@EnableWebMvc` だけで、Jackson・Bean Validation の設定は書いていません |
| `com.example.permit.schedule` | `ReviewScheduleForm` | 登録で受け取る JSON。`@NotBlank`・`@Pattern`・`@NotNull`・`@Size`（javax.validation） |
| | `ReviewSchedule` | 応答に使う record |
| `…schedule.service` | `ReviewScheduleService` | メモリに保持するだけの Service |
| `…schedule.web` | `ReviewScheduleController` | `@RestController`。次のメソッドを持ちます。<br>・登録（`@Valid @RequestBody` → `ResponseEntity.created`）<br>・`@Valid` を付け忘れた登録（比較用）<br>・詳細（`@PathVariable`、見つからなければ `ResponseEntity.notFound()`）<br>・検索（`@RequestParam`。`@DateTimeFormat(iso = DATE)`、`required = false`、`defaultValue`）<br>・`@DateTimeFormat` のない `LocalDate` の受け取り（比較用） |
| | `LegacyCountController` | `@Controller`（比較用）。`@ResponseBody` の付け忘れと、日本語の文字列を返すメソッド |
| `com.example.permit.verify`（test） | `IsoDateWebConfig`、`IsoDateCustomizer` | `WRITE_DATES_AS_TIMESTAMPS` を無効にした比較用の設定 |
| | `Classpath` | `@EnabledIf` 用。Jackson・jsr310 がクラスパスにあるかを返します |
| | `Show` | 応答（status、`sendError` のメッセージ、ヘッダー、本文、解決された例外）をログに出します |

## 確かめたこと（MockMvc）

既定（`mvn test`）の結果です。ログは `log/mvn-test.log` にあります。

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `JsonTest#登録されたメッセージコンバーター` | `@EnableWebMvc` だけで登録されるコンバーター | 次の7つ。<br>`ByteArray`、`String`、`Resource`、`ResourceRegion`、`Source`、`AllEncompassingForm`、`MappingJackson2`（いずれも `…HttpMessageConverter`） |
| `JsonTest#登録すると201とLocation…` | 正常な登録 | 201、`Location: /review-schedules/1`。<br>本文は `{"id":1,"receiptNo":"R-0001","reviewDate":[2026,11,20],"reviewer":"sato"}`。<br>**`LocalDate` は配列で出ました** |
| `IsoDateJsonTest` | `WRITE_DATES_AS_TIMESTAMPS` を無効にする | `"reviewDate":"2026-11-20"` |
| `JsonTest#日本語を含むJSONはUTF_8で書かれる` | `"reviewer":"佐藤"` を登録する | 201、`Content-Type: application/json`（charset なし）。本文の `佐藤` のバイト列は `e4 bd 90 e8 97 a4`（UTF-8） |
| `JsonTest#壊れたJSONは400` | JSON の途中で終わる本文 | 400、`HttpMessageNotReadableException`（`JsonParseException: Unexpected end-of-input …`）。本文は空 |
| `JsonTest#日付の形式が違うJSONは400` | `"reviewDate":"2026/11/20"` | 400、`HttpMessageNotReadableException`（`InvalidFormatException … Text '2026/11/20' could not be parsed at index 4`） |
| `JsonTest#ContentTypeがJSONでなければ415` | `Content-Type: text/plain` | 415、`HttpMediaTypeNotSupportedException` |
| `JsonTest#返せない形式をAcceptで求めると406` | `Accept: application/xml` | 406、`HttpMediaTypeNotAcceptableException` |
| `ArgumentTest#PathVariableで受け取る` | `GET /review-schedules/1` | 200 |
| `ArgumentTest#見つからなければResponseEntityで404` | `GET /review-schedules/999` | 404。本文は空で、解決された例外もなし |
| `ArgumentTest#PathVariableの型変換に失敗すると400` | `GET /review-schedules/abc`（`long`） | 400、`MethodArgumentTypeMismatchException`（`NumberFormatException: For input string: "abc"`）。`sendError` のメッセージはなし |
| `ArgumentTest#RequestParamで受け取る…` | `reviewer` の省略、`limit` の既定値 | `date` だけなら2件、`reviewer=sato` で1件、`limit=1` で1件 |
| `ArgumentTest#必須のRequestParamがないと400` | `date` を付けない | 400、`MissingServletRequestParameterException`。`sendError` のメッセージは `Required request parameter 'date' for method parameter type LocalDate is not present` |
| `ArgumentTest#日付の形式が違うと400` | `@DateTimeFormat(iso = DATE)` に `2026/11/20` | 400、`MethodArgumentTypeMismatchException`（`Parse attempt failed for value [2026/11/20]`） |
| `ArgumentTest#DateTimeFormatなしのLocalDate` | `@DateTimeFormat` のない `LocalDate` | ロケールによって受け付ける形式が変わりました。<br>・MockMvc の既定のロケール（英語）では `11/20/26` だけが通り、`2026-11-20`・`2026/11/20`・`26/11/20` は 400 でした。<br>・ロケールを `ja_JP` にすると、`2026/11/20` が通り、`11/20/26` は 400 でした |
| `MappingTest#存在しないパスは404` | `GET /no-such` | 404（解決された例外なし） |
| `MappingTest#許可されていないメソッドは405…` | `DELETE /review-schedules/1` | 405、`Allow: GET`、メッセージ `Request method 'DELETE' not supported` |
| `MappingTest#ControllerでResponseBodyを付け忘れると…` | `@Controller` で `String` を返す | 本文は空で、`forwardedUrl=count=3`（ビュー名として扱われた） |
| `MappingTest#ResponseBodyを付ければ…` | 同じメソッドに `@ResponseBody` | 200、`text/plain;charset=ISO-8859-1`、本文 `count=3` |
| `MappingTest#日本語の文字列はISO_8859_1で書かれる` | `"件数=3"` を `@ResponseBody` で返す | `text/plain;charset=ISO-8859-1`。バイト列は `3f 3f 3d 33`（`??=3`）。**日本語が `?` に化けました** |
| `ValidationTest#登録されたValidator` | `mvcValidator` Bean のクラス | `OptionalValidatorFactoryBean` |
| `ValidationTest#入力エラーは400で…` | `{"receiptNo":"X-1","reviewDate":null,"reviewer":""}` | 400、`MethodArgumentNotValidException`。本文は空。フィールドエラーは次の3件。<br>・`receiptNo Pattern`（`must match "R-\d{4}"`）<br>・`reviewDate NotNull`（`must not be null`）<br>・`reviewer NotBlank`（`must not be blank`） |
| `ValidationTest#Validを付け忘れると…` | 同じ JSON を `@Valid` のないメソッドへ | 201 で登録された（`"receiptNo":"X-1"`） |

### Jackson の一部をテストのクラスパスから外した結果

Surefire の `classpathDependencyExcludes` を使い、プロファイルで切り替えました。

| プロファイル | テスト | 結果 |
| --- | --- | --- |
| `-P no-jsr310`（`log/mvn-test-no-jsr310.log`） | `WithoutJsr310Test` | 入力（POST）と出力（GET）のどちらも、`HttpMessageConversionException: Type definition error: [simple type, class java.time.LocalDate]` でした。原因は `InvalidDefinitionException: Java 8 date/time type `java.time.LocalDate` not supported by default: add Module "com.fasterxml.jackson.datatype:jackson-datatype-jsr310" to enable handling` です。<br>**この例外は `DefaultHandlerExceptionResolver` で解決されず、`NestedServletException` に包まれて `DispatcherServlet` の外へ出ました** |
| `-P no-jackson`（`log/mvn-test-no-jackson.log`） | `WithoutJacksonTest` | コンバーターから `MappingJackson2HttpMessageConverter` が消えました（6つ）。<br>・JSON の POST は 415（`Content type 'application/json' not supported`）<br>・`List` を返す GET は 406（`Could not find acceptable representation`） |

どちらのプロファイルでも、Jackson と関係のない `MappingTest`（5件）は通っています。ほかのテストは `@EnabledIf` で飛ばしました（Skipped 19）。

## 確かめたこと（Tomcat 9 + curl）

Tomcat の版は 9.0.124、JVM は 17.0.21.1+2 です（`log/tomcat.log` の `VersionLoggerListener`）。

| リクエスト | 結果（`log/curl.log`） |
| --- | --- |
| 正常な登録・詳細・検索 | 201・200・200。`Location: /review-schedules/1`（**コンテキストパス `/mvc` は付かない**）。`reviewDate` は `[2026,11,20]` |
| `ResponseEntity.notFound()` | 404。本文も `Content-Type` もなし |
| 型変換エラー、必須パラメーターなし、日付の形式違い、壊れた JSON、入力エラー（`@Valid`） | すべて 400 で、本文は Tomcat の HTML エラーページ（`text/html;charset=utf-8`）。`Message` 行が出たのは必須パラメーターなしのときだけ |
| `Content-Type: text/plain` | 415（HTML） |
| `DELETE` | 405、`Allow: GET`、HTML の `Message` は `Request method 'DELETE' not supported` |
| マッピングなし | 404（HTML）。ログは `No mapping for GET /mvc/no-such` |
| `@ResponseBody` の付け忘れ | 404（HTML）。ログは `No mapping for GET /mvc/legacy/count=3`。ビュー名 `count=3` へのフォワードが、もう一度 `DispatcherServlet` に来て、マッピングがなかった |
| 日本語の文字列 | `text/plain;charset=ISO-8859-1`、本文は `??=3` |

- `@Valid` の入力エラーが Tomcat 上でも 400 になりました。つまり、Hibernate Validator 6.2.3 は、Tomcat が持つ EL（`lib/el-api.jar`、`lib/jasper-el.jar`。`log/tomcat-lib.log`）で動いています。そのため、`org.glassfish:jakarta.el` は `provided` にして WAR に入れていません。
- `log/tomcat.log` には、11/13 に配備した `ctx*.xml` の起動ログ（`ctx-reverse` の起動失敗を含む）も混ざっています。同じコンテナを使い回しているためです。

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                   # → log/mvn-test.log（25件、Skipped 2）
mvn -B test -P no-jsr310      # → log/mvn-test-no-jsr310.log（25件、Skipped 19）
mvn -B test -P no-jackson     # → log/mvn-test-no-jackson.log（25件、Skipped 19）

mvn -B package                # → target/mvc.war
export MSYS_NO_PATHCONV=1
docker start study-tomcat     # 11/13 で作ったコンテナ（tomcat:9.0-jdk17-temurin）
docker exec study-tomcat mkdir -p /opt/wars /usr/local/tomcat/conf/Catalina/localhost
docker cp target/mvc.war study-tomcat:/opt/wars/mvc.war
docker cp tomcat/mvc.xml study-tomcat:/usr/local/tomcat/conf/Catalina/localhost/mvc.xml
curl -s -i http://localhost:8080/mvc/review-schedules/abc      # ほかのリクエストも含めて → log/curl.log
docker logs --since <起動時刻> study-tomcat                      # → log/tomcat.log
docker stop study-tomcat
```

## 実測で気づいたこと

- テストで `MockMvcResultMatchers.jsonPath(...)`、`header().string(...)`、`content().string(...)` を使うと、コンパイルエラー `org.hamcrest.Matcher にアクセスできません` になりました。Hamcrest はクラスパスにありません（`spring-test` の依存に入っていないため）。そこで、`MvcResult` から値を取り出して JUnit の `assert…` で確かめる形にしました。
- `-P no-jackson` で最初に実行したときは、テストの探索そのものが失敗しました（`NoClassDefFoundError: com/fasterxml/jackson/databind/JsonNode`）。テストクラスのメソッドのシグネチャに Jackson の型があったためです。Jackson の型を使う処理は、別のクラス（`IsoDateCustomizer`）に分けました。

## 依存関係と環境

| 項目 | 値 | 版の根拠 |
| --- | --- | --- |
| `spring-webmvc`、`spring-test` | 5.3.20（`spring-framework-bom`） | 現場と同じ |
| `javax.servlet-api` | 4.0.1（`provided`） | 指示書 |
| `jackson-databind`、`jackson-datatype-jsr310` | 2.12.6（`jackson-bom`） | Spring 5.3.20 自身のビルドで使っている版（[build.gradle L30](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L30)） |
| `hibernate-validator` | 6.2.3.Final | Spring 5.3.20 自身のビルドで使っている版（[build.gradle L127](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L127)）。javax.validation の Bean Validation 2.0 を実装する系列（[Hibernate Validator 6.2 series](https://hibernate.org/validator/releases/6.2/)） |
| `jakarta.validation-api` | 2.0.2（`hibernate-validator` 6.2.3 が持ち込む。パッケージは `javax.validation`） | 明示していません。WAR の `WEB-INF/lib` に `jakarta.validation-api-2.0.2.jar` が入ったことを確認しました |
| `org.glassfish:jakarta.el` | 3.0.4（`provided`） | [Hibernate Validator 6.2 リファレンス 1.1.1](https://docs.hibernate.org/validator/6.2/reference/en-US/html_single/#validator-gettingstarted-uel) の例の版。テストでだけ使います（Tomcat 上では Tomcat の EL を使う） |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 現場と同じ |
| JDK | Temurin 17.0.20.1（テスト）、17.0.21.1+2（`study-tomcat`） | |
| Maven | 3.10.0 | |
| Tomcat | 9.0.124（`tomcat:9.0-jdk17-temurin`） | 11/13 と同じイメージ |
