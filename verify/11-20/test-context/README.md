# verify/11-20/test-context

`11-20_座学資料_TestContextとMockMvc.md` の記述を確かめるプロジェクトです。

- 構成：Boot を使わない Spring MVC（`@EnableWebMvc`）です。Tomcat には配備せず、`mvn test`（MockMvc）だけで確かめます。packaging は jar です。
- 題材：「審査予定」（`/review-schedules`）です。11/20 の演習の申請 API とは別にしています。
- DB・Docker：使っていません。

## 版

| ライブラリ | 版 | 根拠 |
| --- | --- | --- |
| Spring Framework（`spring-framework-bom`） | 5.3.20 | 指示書の固定版 |
| JUnit（`junit-bom`） | 5.10.2 | 指示書の固定版 |
| `javax.servlet-api` | 4.0.1（provided） | 指示書の固定版（4.0.x） |
| Jackson（`jackson-bom`） | 2.12.6 | 11/17・11/18 と同じ。Spring 5.3.20 の `build.gradle` L30 |
| Hibernate Validator ／ `org.glassfish` の EL | 6.2.3.Final ／ 3.0.4 | 11/17・11/18 と同じ |
| `mockito-core` | 4.5.1 | 11/19 と同じ。Spring 5.3.20 の `build.gradle` L201-205 |
| `json-path` | 2.6.0 | MockMvc の `jsonPath(...)` で使います。Spring 5.3.20 の `build.gradle` L220 |
| `hamcrest` | 2.1 | 計画では足す予定がありませんでした。<br>`jsonPath(...).value(...)` には `value(Matcher)` の多重定義があるため、hamcrest がないとコンパイルできませんでした（`log/mvn-test-without-hamcrest.log`）。<br>版は Spring 5.3.20 の `build.gradle` L192 です |
| `slf4j-jdk14` | 1.7.30 | 計画では足す予定がありませんでした。下の「ログの出し方」を見てください。<br>版は、`json-path` 2.6.0 が連れてくる `slf4j-api` 1.7.30 に合わせました（`log/mvn-dependency-tree.log`） |

`spring-test` 5.3.20 の pom には `spring-core` しか書かれていないため、`json-path`・`hamcrest` は自分で足す必要があります。

## ログの出し方

spring-test のキャッシュのログ（DEBUG）を、JUL（`java.util.logging`）で出しています。

- 設定は `src/test/resources/logging.properties` です。surefire の `argLine` で読ませています。
  - `org.springframework.test.context.cache` を `FINE`（spring-jcl の DEBUG）にしています。
  - レベル名（`%4$s`）は出していません。日本語のロケールでは、`FINE` が「普通」と訳されて出たためです。
- **`json-path` を足しただけでは、ログが1行も出ませんでした**（`log/mvn-test-slf4j-nop.log`）。
  - `json-path` 2.6.0 は `slf4j-api` 1.7.30 を連れてきます。
  - spring-jcl は、`slf4j-api` がクラスパスにあると、JUL ではなく SLF4J を選びます（`LogAdapter` L63-66）。
  - SLF4J の実装がないので、`SLF4J: Defaulting to no-operation (NOP) logger implementation` と出て、すべて捨てられました。
  - 対策として `slf4j-jdk14` を足しました。SLF4J の出力が JUL に流れます。
- 現場のログライブラリ（Logback・Log4j 2 など）は分かっていません。現場では、そのライブラリの設定で `org.springframework.test.context.cache` を DEBUG にします。

## テストの実行順

キャッシュの実測は、テストクラスの実行順で結果が変わります。そこで、`src/test/resources/junit-platform.properties` で `junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$ClassName` を指定し、クラス名（パッケージ名を含む）の順に固定しています。

- 実行順は `cache.C01…` → `cache.C12…` → `inject.…` → `mock.M01…` → `mock.M03…` → `mvc.…` です。
- `M02NoStubTest` は、わざと `M01StubTest` の後に動くことに頼っています。M01 が先に動いていないときは、`assumeTrue` で飛ばします。

## 構成

| パッケージ | クラス | 役割 |
| --- | --- | --- |
| `com.example.permit.config` | `RootConfig` | `…schedule.service` を走査します |
| | `WebConfig` | `@EnableWebMvc`。`…schedule.web` を走査します。<br>`addInterceptors`：`/review-schedules/**` に `TraceInterceptor`<br>`extendMessageConverters`：`WRITE_DATES_AS_TIMESTAMPS` を無効にする（11/17 と同じ） |
| `com.example.permit.trace` | `TraceInterceptor` | `preHandle` で、応答ヘッダー `X-Trace: interceptor` を足します |
| `com.example.permit.schedule` | `ReviewSchedule`、`ReviewScheduleForm`、`ReviewerUnavailableException` | 11/18 と同じ |
| `…schedule.service` | `ReviewScheduleService` | インターフェース（テストでモックにする） |
| | `InMemoryReviewScheduleService` | `@Service`。担当者が `tanaka` なら業務例外を投げます。コンストラクタで `[bean] … を生成` と出すので、コンテキストを作った回数を数えられます |
| `…schedule.web` | `ReviewScheduleController` | 登録（`@Valid`）と詳細 |
| | `ScheduleAdvice` | `@RestControllerAdvice`。入力エラーを 400、業務例外を 409 の JSON にします |
| `com.example.permit.verify`（test） | `MockServiceConfig` | `ReviewScheduleService` の Mockito のモックを `@Bean` にします |
| | `Show`、`Requests` | 応答の表示と、リクエストの組み立て |
| `…verify.cache` | `C01`〜`C12`、`AbstractRootWebTest`、`Ctx` | コンテキストのキャッシュ |
| `…verify.inject` | `InjectionStylesTest` | 注入の3つの方法 |
| | `ContextOnlyConstructorTest` | `@Autowired` なしのコンストラクタで、`WebApplicationContext` だけを受け取る |
| | `ConstructorWithoutAutowiredDemoTest`、`MissingWebAppConfigurationDemoTest` | 失敗を見せるテスト（タグ `failure-demo`） |
| `…verify.mock` | `M01StubTest`、`M02NoStubTest`、`M03ResetTest` | キャッシュされたモックの状態 |
| `…verify.mvc` | `StandaloneSetupTest`、`WebAppContextSetupTest` | 2つのセットアップの比較 |

## 確かめたこと

`mvn test` の結果は 27 件で、すべて成功しました（`log/mvn-test.log`）。`-Pfailure-demo` では 2 件を動かし、2 件ともエラーでした（`log/mvn-test-failure-demo.log`）。

### コンテキストのキャッシュ

`[ctx]` の行（テストが受け取ったコンテキスト）と、spring-test のログ（`Storing ApplicationContext`＝作った、`Retrieved ApplicationContext`＝キャッシュから出した）から作った表です。統計は、クラスの最後に出た `cache statistics` の行です。

| クラス | 設定 | コンテキスト | 統計（size ／ missCount） |
| --- | --- | --- | --- |
| C01 | `@SpringJUnitWebConfig({ RootConfig, WebConfig })` | 新しく作った（1293226111） | 1 ／ 1 |
| C02 | C01 と同じ | **C01 と同じものを再利用**（1293226111） | 1 ／ 1 |
| C03 | `{ WebConfig, RootConfig }`（順番だけ逆） | 新しく作った | 2 ／ 2 |
| C04 | `@SpringJUnitConfig(RootConfig)` | 新しく作った（`GenericApplicationContext`） | 3 ／ 3 |
| C05 | `@SpringJUnitWebConfig(RootConfig)` | 新しく作った（`GenericWebApplicationContext`、1945836927） | 4 ／ 4 |
| C06 | C01 ＋ `@ActiveProfiles("demo")` | 新しく作った | 5 ／ 5 |
| C07 | C01 ＋ `@TestPropertySource(properties = "review.limit=3")` | 新しく作った | 6 ／ 6 |
| C08 | C01 ＋ `@DirtiesContext` | C01 と同じものを再利用。クラスの後に捨てられた | 6 ／ 6 |
| C09 | C01 と同じ | **新しく作った**（1601800698）。C08 が捨てたため | 6 ／ 7 |
| C10 | `@ContextHierarchy`（Root：`RootConfig` ← Servlet：`WebConfig`）＋ `@WebAppConfiguration` | 子は新しく作った（64989209）。**親は C05 のもの（1945836927）を再利用** | 7 ／ 8、`parentContextCount = 1` |
| C11 | C10 と同じ | C10 と同じものを再利用 | 7 ／ 8 |
| C12 | `AbstractRootWebTest`（C01 と同じ設定）を継承するだけ | C09 のものを再利用（1601800698） | 7 ／ 8 |
| `ContextOnlyConstructorTest` | C01 と同じ | C09 のものを再利用 | 7 ／ 8 |
| `InjectionStylesTest` | `@SpringJUnitConfig(RootConfig)` | C04 のものを再利用 | 7 ／ 8 |
| `M01`〜`M03`、`WebAppContextSetupTest` | `@SpringJUnitWebConfig({ MockServiceConfig, WebConfig })` | M01 で作り、残りは再利用 | 8 ／ 9 |

- `hitCount` は、コンテキストを取り出すたびに増えます（テストが1件のクラスで、7〜11回増えました）。「何クラスが再利用したか」は、`missCount` と `size` で見ます。
- キーのログには `testClass = …` が出ますが、キーの比較（`MergedContextConfiguration#equals`）には含まれていません。そのため、C02 は C01 のコンテキストを受け取りました。
- `[bean] InMemoryReviewScheduleService を生成` は 7 回、`[bean] モックの ReviewScheduleService を生成` は 1 回出ました。`RootConfig` を含むコンテキストは C01・C03・C04・C05・C06・C07・C09 の 7 回で、表の「新しく作った」と一致します。

### 2つのセットアップ

| リクエスト | `standaloneSetup(controller)` | `standaloneSetup` ＋ 足したもの | `webAppContextSetup`（`MockServiceConfig` ＋ `WebConfig`） |
| --- | --- | --- | --- |
| `GET /review-schedules/1` | 200。`reviewDate` は `[2026,11,20]`、`X-Trace` なし | `addInterceptors` ＋ `setMessageConverters` で、`"2026-11-20"`、`X-Trace: interceptor` | 200。`"2026-11-20"`、`X-Trace: interceptor` |
| 入力エラー | 400、本文なし（`resolvedException` は `MethodArgumentNotValidException`） | `setControllerAdvice` で、400 の `{"code":"INVALID_INPUT","errors":[…3件…]}` | 400 の `{"code":"INVALID_INPUT",…}` |
| 業務例外（担当者 `tanaka`） | `mvc.perform` が `NestedServletException`（原因は `ReviewerUnavailableException`）を投げた | `setControllerAdvice` で、409 の `{"code":"REVIEWER_UNAVAILABLE","reviewer":"tanaka"}` | 409（同じ本文） |

### キャッシュされたモック

- M01 でスタブを書き、`reset` しないで終わりました。
- M02 はスタブを書いていないのに、`GET /review-schedules/1` が 200 で、M01 のスタブの値が返りました。
  - M02 が何もしないうちに、モックには `[reviewScheduleService.find(1L);]`（M01 の呼び出し）が記録されていました。
  - M01 と M02 のモックは同じもの（910889057）でした。
- M03 は `@BeforeEach` で `Mockito.reset` しました。呼び出しの記録は空になり、`GET` は 404 になりました（スタブしていない `find` は `Optional.empty()` を返します）。

### 失敗を見せるテスト（`-Pfailure-demo`）

| クラス | 結果 |
| --- | --- |
| `ConstructorWithoutAutowiredDemoTest`（`(WebApplicationContext, ReviewScheduleService)` のコンストラクタに `@Autowired` を付けない） | `ParameterResolutionException: No ParameterResolver registered for parameter [… ReviewScheduleService arg1] in constructor […]`。<br>1つめの `WebApplicationContext` は問題なく、2つめの Service で失敗しました（`WebApplicationContext` だけなら動くことは、`ContextOnlyConstructorTest` で確かめました） |
| `MissingWebAppConfigurationDemoTest`（`@SpringJUnitConfig` で `WebConfig` を読む） | `IllegalStateException: Failed to load ApplicationContext`。原因は `resourceHandlerMapping` の `IllegalStateException: No ServletContext set` |

## 動かし方

```
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                    # 27 件
mvn -B test -Pfailure-demo     # 2 件（2 件ともエラーになるのが正しい）
```

キャッシュのログだけを見るには、次のようにします。

```
grep -E "Storing ApplicationContext|\[ctx\]|cache statistics" log/mvn-test.log
```

ログは、日本語の文字化けを避けるため `MAVEN_OPTS='-Dfile.encoding=UTF-8'` を付けて取りました。

`log/` のうち、次の2つは比較のために残した途中の状態のログです。いまの `pom.xml` で動かしても同じにはなりません。

| ログ | 取ったときの状態 |
| --- | --- |
| `mvn-test-without-hamcrest.log` | `hamcrest` と `slf4j-jdk14` を足す前（テストのコンパイルで失敗） |
| `mvn-test-slf4j-nop.log` | `hamcrest` を足し、`slf4j-jdk14` を足す前。`ContextOnlyConstructorTest` もまだなかった（26 件） |
