# 11/20（金） 座学資料：Spring TestContext と MockMvc

演習に入る前に読む資料です。この資料で確かめるのは次の3点です。

- `@SpringJUnitConfig`・`@SpringJUnitWebConfig` が**何を起動するか**、起動したコンテキストが**どの条件で再利用され、どの条件で作り直されるか**
- MockMvc の `standaloneSetup` と `webAppContextSetup` で、`@ControllerAdvice`・Interceptor・JSON の設定が**効くか効かないか**
- 既存のテストクラスを読んで、**どの設定で何が起動しているか**を言えるようにすること

11/19 は Spring を使わずに、JUnit と Mockito だけで Service をテストしました。今日は Spring のコンテキストを起動して、Controller を MockMvc でテストします。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 書籍との違い | 5分 |
| 1 | `SpringExtension`・`@SpringJUnitConfig`・`@SpringJUnitWebConfig` | 15分 |
| 2 | コンテキストのキャッシュ | 20分 |
| 3 | `standaloneSetup` と `webAppContextSetup` | 25分 |
| 4 | Spring のテストで Mockito のモックを Bean にする | 15分 |
| 5 | 既存のテストクラスの読み方 | 10分 |

- 1〜4節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：Testing …]`：Spring Framework 5.3.20 のリファレンスの [Testing](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html) の章です。節の見出しで示します
    - スケジュールのリンク（`docs/5.3.x`）は、いまは 5.3.39 の文書を開きます。今日引用する節を 5.3.20 と比べると、本文は同じでした。違いは「Setup Choices」と「Defining Expectations」のコード例だけです
    - 5.3.20 の「Setup Choices」の Java の例は、引数で受け取った `wac` ではなく `this.wac` を使っています（このクラスに `wac` というフィールドはありません）。5.3.39 では `wac` に直っています。3節の例は `wac` で書いています
  - `[一次情報：… Javadoc]`：Spring 5.3 の Javadoc（`docs/5.3.x`）。引用した箇所は、5.3.20 のソースのコメントと同じ文面であることを確かめています
  - `[ソース：v5.3.20 …]`：Spring Framework 5.3.20 のソース（GitHub の `v5.3.20` タグ）。0節だけ Spring Boot 3.2.0 のソース（`[ソース：Boot v3.2.0 …]`）
  - `[実測：verify/11-20/test-context …]`：`mvn test` の結果。ログ（`log/mvn-test.log`、`log/mvn-test-failure-demo.log`）からコピーしています
- 版は、Spring 5.3.20、JUnit 5.10.2、Mockito 4.5.1（11/19 と同じ）です。MockMvc の JSON の検証に使う `json-path` は 2.6.0、`hamcrest` は 2.1 にしました。どちらも Spring 5.3.20 自身のビルドが使っている版です [ソース：v5.3.20 build.gradle L192](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L192)、[同 L220](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L220)。
  - 現場で MockMvc を使っているか、使っているならどの版かは分かっていません【未確認】。
- 題材は、これまでと同じ「審査予定」（`/review-schedules`）です。11/20 の演習（申請の API）とは別にしています。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| Controller のテストを、`standaloneSetup` と `webAppContextSetup` の2通りで書く | 3 |
| ステータスコード、JSON の中身、入力エラー時の `@ControllerAdvice` の応答を検証する | 3 |
| 設定クラスの組み合わせを変えて、コンテキストが再利用される条件をログで確かめる | 2 |
| 2つのセットアップ方法の使い分けを、Javadoc を根拠に説明できる | 3 |
| 既存のテストクラスを読んで、どの設定で何が起動しているかを言える | 1、2、5 |

---

## 0. 書籍との違い

書籍（『改訂新版 Spring Framework超入門』）には、テストの章がありません。書籍が Spring Boot を使っているかは、本文で確かめていません【未確認】（11/13 午前の資料の0節と同じ）。

Web で Spring のテストを調べると、Boot のアノテーションを使った例が多く見つかります。次の3つは Boot のもので、Boot を使わない現場では使えません。

| Boot のアノテーション | 何をするか（Boot 3.2.0 のソースで確認） | 現場（Spring 5.3.20、Boot なし）で書くもの |
|---|---|---|
| `@SpringBootTest`（パッケージ `org.springframework.boot.test.context`） | `@ExtendWith(SpringExtension.class)` に加えて、Boot 専用の起動処理を使う [ソース：Boot v3.2.0 SpringBootTest.java L80-81](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test/src/main/java/org/springframework/boot/test/context/SpringBootTest.java#L80-L81)。設定クラスを書かなければ、`@SpringBootConfiguration` を自動で探す [ソース：同 L53-56](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test/src/main/java/org/springframework/boot/test/context/SpringBootTest.java#L53-L56) | `@SpringJUnitConfig`・`@SpringJUnitWebConfig` に、**設定クラスを自分で並べる**（1節） |
| `@WebMvcTest` | MVC の部品（`@Controller`・`@ControllerAdvice`・`Filter`・`WebMvcConfigurer` など）だけを読み、`@Service` などは読まない [ソース：Boot v3.2.0 WebMvcTest.java L43-51](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test-autoconfigure/src/main/java/org/springframework/boot/test/autoconfigure/web/servlet/WebMvcTest.java#L43-L51)。MockMvc も用意する [ソース：同 L53-56](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test-autoconfigure/src/main/java/org/springframework/boot/test/autoconfigure/web/servlet/WebMvcTest.java#L53-L56)。コンテキストの Filter は、既定で MockMvc に登録される [ソース：Boot v3.2.0 AutoConfigureMockMvc.java L53-57](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test-autoconfigure/src/main/java/org/springframework/boot/test/autoconfigure/web/servlet/AutoConfigureMockMvc.java#L53-L57) | `MockMvcBuilders.webAppContextSetup(wac)` か `standaloneSetup(...)` で、**MockMvc を自分で組み立てる**。Filter も `addFilters` で自分で足す（3節） |
| `@MockBean`（パッケージ `org.springframework.boot.test.mock.mockito`） | モックを Bean として登録する。既定では、**テストメソッドの後に自動で reset する** [ソース：Boot v3.2.0 MockBean.java L153-157](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test/src/main/java/org/springframework/boot/test/mock/mockito/MockBean.java#L153-L157)、[ソース：Boot v3.2.0 ResetMocksTestExecutionListener.java L64-69](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-test/src/main/java/org/springframework/boot/test/mock/mockito/ResetMocksTestExecutionListener.java#L64-L69) | モックを返す `@Bean` メソッドを、テスト用の設定クラスに自分で書く。**reset も自分で書く**（4節） |

Spring のリファレンスも、キャッシュのキーの説明で `@MockBean` を「Spring Boot のテストの機能」と書いています [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)。

`@SpringJUnitConfig`・`@SpringJUnitWebConfig`・`SpringExtension`・MockMvc は、Boot ではなく `spring-test` のものです。現場でもそのまま使えます。

---

## 1. `SpringExtension`・`@SpringJUnitConfig`・`@SpringJUnitWebConfig`

### 何のための仕組みか

JUnit のテストから Spring のコンテキストを起動し、テストクラスに Bean を渡すための仕組みです。JUnit の拡張（`SpringExtension`）が、テストクラスの設定を読んでコンテキストを作ります [一次情報：Testing「SpringExtension for JUnit Jupiter」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-junit-jupiter-extension)。

### 構文とルール

**2つのアノテーションは、3つのアノテーションを合成したもの**

| アノテーション | 中身 | 作られるコンテキスト |
|---|---|---|
| `@SpringJUnitConfig` | `@ExtendWith(SpringExtension.class)` ＋ `@ContextConfiguration` [ソース：v5.3.20 SpringJUnitConfig.java L45-46](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/junit/jupiter/SpringJUnitConfig.java#L45-L46) | `GenericApplicationContext` [実測：verify/11-20/test-context `C04NonWebRootTest`] |
| `@SpringJUnitWebConfig` | 上の2つ ＋ `@WebAppConfiguration` [ソース：v5.3.20 SpringJUnitWebConfig.java L49-51](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/junit/jupiter/web/SpringJUnitWebConfig.java#L49-L51) | `GenericWebApplicationContext` [実測：verify/11-20/test-context `C05WebRootOnlyTest`] |

- `value`（`classes`）に、起動に使う設定クラスを並べます。`@ContextConfiguration#classes` の別名です [ソース：v5.3.20 SpringJUnitConfig.java L53-63](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/junit/jupiter/SpringJUnitConfig.java#L53-L63)。
- `@EnableWebMvc` の設定クラス（`WebConfig`）を読むときは、`@SpringJUnitWebConfig` を使います。理由は「間違えやすい点」で説明します。

```java
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class WebAppContextSetupTest { ... }
```

**テストに Bean を渡す3つの方法**

| 方法 | 書き方 | 根拠 |
|---|---|---|
| フィールド | `@Autowired ReviewScheduleService service;` | [実測：verify/11-20/test-context `InjectionStylesTest`] |
| コンストラクタ | **`@Autowired` を付けたコンストラクタ**。`ApplicationContext` 型（`WebApplicationContext` を含む）の引数だけは、`@Autowired` なしでも渡る | [一次情報：Testing「Constructor Injection」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-junit-jupiter-di-constructor)、[実測：verify/11-20/test-context `ContextOnlyConstructorTest`] |
| テストメソッド・`@BeforeEach` などの引数 | `void test(@Autowired ReviewScheduleService service)`。`ApplicationContext` 型（`WebApplicationContext` を含む）なら `@Autowired` は不要 | [一次情報：Testing「Method Injection」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-junit-jupiter-di-method) |

3つの方法で受け取った Bean は、同じインスタンスでした [実測：verify/11-20/test-context `InjectionStylesTest`]。

```
[inject] field=436949795, constructor=436949795, parameter=436949795
```

`@BeforeEach` の引数には、JUnit の `TestInfo` と Spring の `ApplicationContext` を並べられます [実測：同 `InjectionStylesTest#beforeEach`]。

### 間違えやすい点

- **テストクラスのコンストラクタは、`@Autowired` を付けないと、Bean の引数を Spring が解決しません。**
  - ふつうの Bean は、コンストラクタが1つなら `@Autowired` を省けます（11/13 午前の資料1節）。
  - テストクラスは違います。`@Autowired` がないとき、Bean の引数まで自動で渡るのは、次のどちらかのときだけです [一次情報：Testing「@TestConstructor」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#integration-testing-annotations-testconstructor)。
    - `@TestConstructor(autowireMode = ALL)` を付けたとき
    - `spring.test.constructor.autowire.mode` を `all` にしたとき
  - **`ApplicationContext` 型の引数だけは例外です。** `WebApplicationContext` だけを受け取るコンストラクタは、`@Autowired` なしで動きました [実測：verify/11-20/test-context `ContextOnlyConstructorTest`]。
  - `(WebApplicationContext wac, ReviewScheduleService service)` のように Service を足すと、テストは次のエラーになりました。エラーになったのは2つめの引数（`arg1`）です [実測：verify/11-20/test-context `ConstructorWithoutAutowiredDemoTest`、log/mvn-test-failure-demo.log]。
    ```
    org.junit.jupiter.api.extension.ParameterResolutionException: No ParameterResolver registered for parameter
    [com.example.permit.schedule.service.ReviewScheduleService arg1] in constructor [...]
    ```
  - 引数を足したときに初めて壊れるので、テストクラスのコンストラクタには、最初から `@Autowired` を付けておくのが安全です。
- **`@EnableWebMvc` の設定クラスを `@SpringJUnitConfig` で読むと、コンテキストが起動しません。**
  - 次のエラーになりました [実測：verify/11-20/test-context `MissingWebAppConfigurationDemoTest`、log/mvn-test-failure-demo.log]。
    ```
    java.lang.IllegalStateException: Failed to load ApplicationContext
    Caused by: ... Error creating bean with name 'resourceHandlerMapping' ...
    Caused by: java.lang.IllegalStateException: No ServletContext set
    ```
  - MVC の設定の `resourceHandlerMapping` が、`ServletContext` があることを確かめているためです [ソース：v5.3.20 WebMvcConfigurationSupport.java L583-591](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/config/annotation/WebMvcConfigurationSupport.java#L583-L591)。
  - `@WebAppConfiguration`（`@SpringJUnitWebConfig` に含まれる）を付けると、テスト用の `ServletContext`（`MockServletContext`）が用意されます [一次情報：Testing「Loading a WebApplicationContext」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-web)。

### 確認問題

**Q1-1.** 次のテストクラスは動いていました。モックの Service を検証するために、コンストラクタに引数を足したところ、テストが始まる前にエラーになりました。どこを直しますか。

```java
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class ReviewScheduleApiTest {
    private final MockMvc mvc;
    private final ReviewScheduleService service;

    ReviewScheduleApiTest(WebApplicationContext wac, ReviewScheduleService service) {   // service を足した
        this.mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        this.service = service;
    }
}
```

**Q1-2.** `@SpringJUnitConfig({ RootConfig.class, WebConfig.class })` と書いたテストが `No ServletContext set` で失敗しました。何が足りないですか。

### 解答

**A1-1.** コンストラクタに `@Autowired` を付けます。

- 足す前に動いていたのは、引数が `WebApplicationContext`（`ApplicationContext` 型）だけだったからです [一次情報：Testing「Constructor Injection」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-junit-jupiter-di-constructor)、[実測：verify/11-20/test-context `ContextOnlyConstructorTest`]。
- `ReviewScheduleService` のような Bean の引数は、`@Autowired`（または `@TestConstructor(autowireMode = ALL)`）がないと Spring が解決しません。`ParameterResolutionException` になります [実測：verify/11-20/test-context `ConstructorWithoutAutowiredDemoTest`]。

**A1-2.** `@WebAppConfiguration` が足りません。`@SpringJUnitWebConfig` に書き換えます。`@EnableWebMvc` の設定は `ServletContext` を必要とします [ソース：v5.3.20 WebMvcConfigurationSupport.java L583-591](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/config/annotation/WebMvcConfigurationSupport.java#L583-L591)、[実測：verify/11-20/test-context `MissingWebAppConfigurationDemoTest`]。

---

## 2. コンテキストのキャッシュ

### 何のための仕組みか

コンテキストの起動には時間がかかります。そこで spring-test は、一度作ったコンテキストを**キャッシュし、同じ設定のテストで再利用**します [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)。

再利用されると速くなります。その反面、**Bean の状態（モックのスタブなど）が、別のテストクラスに持ち越されます**（4節）。

### 構文とルール

**キーになるもの**

キャッシュのキーは `MergedContextConfiguration` です [ソース：v5.3.20 MergedContextConfiguration.java L51-55](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/MergedContextConfiguration.java#L51-L55)。`equals` では、次のものを比べています [ソース：同 L415-460](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/MergedContextConfiguration.java#L415-L460)。

- クラス自体（Web 用の `WebMergedContextConfiguration` かどうか）
- `locations`・`classes`（設定クラス。**配列として、順番も含めて比べる**）
- `contextInitializerClasses`
- `activeProfiles`（`@ActiveProfiles`）
- `propertySourceLocations`・`propertySourceProperties`（`@TestPropertySource`）
- `contextCustomizers`
- `parent`（`@ContextHierarchy` の親）
- `contextLoader`

Web のときは、さらに `resourceBasePath`（`@WebAppConfiguration` の値）も比べます [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)。**テストクラスそのものは、キーに含まれません。**

**実測：どの条件で再利用され、どの条件で作り直されるか**

テストクラスをクラス名の順に動かし、それぞれが受け取ったコンテキストを記録しました [実測：verify/11-20/test-context `cache.C01`〜`C12`、log/mvn-test.log]。

| クラス | 設定 | 結果 | 根拠になるキーの違い |
|---|---|---|---|
| C01 | `@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })` | 新しく作った | （最初） |
| C02 | C01 と同じ | **C01 のものを再利用** | なし |
| C03 | `{ WebConfig.class, RootConfig.class }` | 新しく作った | `classes` の**順番** |
| C04 | `@SpringJUnitConfig(RootConfig.class)` | 新しく作った | — |
| C05 | `@SpringJUnitWebConfig(RootConfig.class)` | 新しく作った | C04 と比べて、Web かどうか |
| C06 | C01 ＋ `@ActiveProfiles("demo")` | 新しく作った | `activeProfiles` |
| C07 | C01 ＋ `@TestPropertySource(properties = "review.limit=3")` | 新しく作った | `propertySourceProperties` |
| C08 | C01 ＋ `@DirtiesContext` | C01 のものを再利用し、クラスの後に捨てた | なし |
| C09 | C01 と同じ | **新しく作った** | なし。C08 が捨てたため |
| C10 | `@ContextHierarchy`（親 `RootConfig`、子 `WebConfig`）＋ `@WebAppConfiguration` | 子は新しく作った。**親は C05 のものを再利用** | 子は `parent` が違う。親は C05 とキーが同じ |
| C11 | C10 と同じ | C10 のものを再利用 | なし |
| C12 | C01 と同じ設定の親クラスを継承するだけ | C09 のものを再利用 | なし |

- C03 では、同じ2つの設定クラスでも、**順番を変えただけで別のコンテキスト**になりました。`classes` を `Arrays.equals` で比べているためです [ソース：v5.3.20 MergedContextConfiguration.java L427](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/MergedContextConfiguration.java#L427)。
- C04 と C05 は、設定クラスは同じでも、`getClass()` が違う（Web かどうか）ので別のキーです [ソース：同 L419](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/MergedContextConfiguration.java#L419)。
- `@DirtiesContext` をクラスに付けたときの既定は、クラスの後に捨てる（`AFTER_CLASS`）です [ソース：v5.3.20 DirtiesContext.java L108](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/annotation/DirtiesContext.java#L108)。
- C10 の親（`RootConfig` だけの Web のコンテキスト）は、C05 とキーが同じでした。そのため、C05 で作ったものが親として使われました（`[ctx] C10HierarchyATest -> context=64989209 (GenericWebApplicationContext), parent=1945836927`。1945836927 は C05 のコンテキスト）。

**ログで確かめる方法**

- 統計を見るには、ロガー `org.springframework.test.context.cache` を DEBUG にします [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)、[ソース：v5.3.20 ContextCache.java L54](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/ContextCache.java#L54)。
- 出るログは次の3種類です [ソース：v5.3.20 DefaultCacheAwareContextLoaderDelegate.java L119-146](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/DefaultCacheAwareContextLoaderDelegate.java#L119-L146)。
  - `Storing ApplicationContext [番号] in cache under key [...]`：新しく作った
  - `Retrieved ApplicationContext [番号] from cache with key [...]`：キャッシュから出した
  - `Spring test ApplicationContext cache statistics: [... size = …, hitCount = …, missCount = …]`：統計

実際のログ（C01 と C02）です [実測：verify/11-20/test-context log/mvn-test.log]。キーは長いので、途中を省きました。

```
... Storing ApplicationContext [1293226111] in cache under key [[WebMergedContextConfiguration@c2e3264 testClass = C01RootWebATest, locations = '{}', classes = '{class com.example.permit.config.RootConfig, class com.example.permit.config.WebConfig}', ..., activeProfiles = '{}', ..., resourceBasePath = 'src/main/webapp', contextLoader = '...WebDelegatingSmartContextLoader', parent = [null]]]
... cache statistics: [DefaultContextCache@107f4980 size = 1, maxSize = 32, parentContextCount = 0, hitCount = 0, missCount = 1]
（C02）
... Retrieved ApplicationContext [1293226111] from cache with key [[WebMergedContextConfiguration@... testClass = C02RootWebBTest, ...]]
```

- **キーのログには `testClass = …` が出ますが、比べてはいません**（`equals` に含まれていない）。C02 のログに「`testClass = C02RootWebBTest` のキーで、C01 が作ったコンテキストを出した」とあるのは、そのためです。
- **`hitCount` は、テストクラスの数ではありません。** コンテキストを取り出すたびに増えます [ソース：v5.3.20 DefaultContextCache.java L122-132](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/DefaultContextCache.java#L122-L132)。テストが1件のクラスでも、7〜11回増えました [実測：同 log/mvn-test.log]。作り直した回数は `missCount` で、いま持っている数は `size` で見ます。

**キャッシュの範囲と上限**

- キャッシュは static 変数です [ソース：v5.3.20 DefaultCacheAwareContextLoaderDelegate.java L46-49](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/DefaultCacheAwareContextLoaderDelegate.java#L46-L49)。同じ JVM の中でだけ再利用されます。
  - ビルドツールがテストごとに JVM を分けると、キャッシュは効きません [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)。
- 上限の既定は 32 個です [ソース：v5.3.20 ContextCache.java L61](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/ContextCache.java#L61)。超えると、最も長く使われていないものから閉じられます。上限は、システムプロパティ `spring.test.context.cache.maxSize` で変えられます [一次情報：Testing「Context Caching」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#testcontext-ctx-management-caching)。

### 間違えやすい点

- **ログライブラリが入っていないと、DEBUG にしてもログが出ないことがあります。**
  - verify のプロジェクトでは、`json-path` を足しただけで、キャッシュのログが1行も出なくなりました。代わりに `SLF4J: Defaulting to no-operation (NOP) logger implementation` と出ました [実測：verify/11-20/test-context log/mvn-test-slf4j-nop.log]。
  - 原因は次のとおりです。
    - `json-path` 2.6.0 は `slf4j-api` を連れてきます [実測：同 log/mvn-dependency-tree.log]。
    - Spring のログ（spring-jcl）は、`slf4j-api` があると、JUL ではなく SLF4J に出力します [ソース：v5.3.20 LogAdapter.java L63-66](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jcl/src/main/java/org/apache/commons/logging/LogAdapter.java#L63-L66)。
    - SLF4J の実装が入っていなかったので、ログが捨てられました。
  - 現場のログライブラリは分かっていません【未確認】。ログが出ないときは、まず「Spring のログがどのライブラリに流れているか」を確かめてください。
- **設定クラスの書き方を少し変えただけで、コンテキストが増えます。** 順番の違い（C03）、`@ActiveProfiles` や `@TestPropertySource` を1クラスだけに付ける（C06・C07）、`@DirtiesContext`（C09）などです。テストが遅いときは、`missCount` と `size` を見ます。

### 確認問題

**Q2-1.** テストクラス A は `@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })`、B は `@SpringJUnitWebConfig({ WebConfig.class, RootConfig.class })` です。A の後に B を動かすと、B は A のコンテキストを再利用しますか。

**Q2-2.** キャッシュの統計で `hitCount = 125` と出ました。これは「125 個のテストクラスがコンテキストを再利用した」という意味ですか。

### 解答

**A2-1.** 再利用しません。`classes` は順番も含めて比べるので、別のキーになります [ソース：v5.3.20 MergedContextConfiguration.java L427](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/MergedContextConfiguration.java#L427)、[実測：verify/11-20/test-context `C03WebRootOrderTest`]。

**A2-2.** 違います。`hitCount` は、キャッシュからコンテキストを取り出すたびに増えます。1つのテストクラスでも何回も取り出します [ソース：v5.3.20 DefaultContextCache.java L122-132](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/context/cache/DefaultContextCache.java#L122-L132)。実測では、テストが1件のクラスで 7〜11 回増えました。`hitCount = 125` になったのは、14 クラス（C01〜C12、`ContextOnlyConstructorTest`、`InjectionStylesTest`）が終わったときで、そのうち再利用したのは 6 クラスでした（`missCount = 8`）[実測：verify/11-20/test-context log/mvn-test.log の `InjectionStylesTest` の最後の統計]。

---

## 3. `standaloneSetup` と `webAppContextSetup`

### 何のための仕組みか

MockMvc は、Tomcat を起動せずに、`DispatcherServlet` にリクエストを通してテストする仕組みです。サーブレットの API は `spring-test` の模擬実装を使います [一次情報：Testing「MockMvc vs End-to-End Tests」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#spring-mvc-test-vs-end-to-end-integration-tests)。

MockMvc の作り方は2通りです [一次情報：MockMvcBuilders Javadoc](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/MockMvcBuilders.html)。

| 作り方 | Javadoc の説明 |
|---|---|
| `webAppContextSetup(WebApplicationContext)` | 起動済みの `WebApplicationContext` を渡す。`DispatcherServlet` は、MVC の部品と Controller を**そのコンテキストから探す** [一次情報：MockMvcBuilders#webAppContextSetup](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/MockMvcBuilders.html#webAppContextSetup-org.springframework.web.context.WebApplicationContext-) |
| `standaloneSetup(Object... controllers)` | **Controller のインスタンスを渡し**、MVC の部品は**プログラムで組み立てる**。Controller とその依存を、ふつうの単体テストのように自分で作れる。MVC の最小限の部品は自動で作られ、MVC Java config と同じことをビルダーのメソッドで設定できる [一次情報：MockMvcBuilders#standaloneSetup](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/MockMvcBuilders.html#standaloneSetup-java.lang.Object...-) |

### 構文とルール

```java
// webAppContextSetup：設定クラスごと起動したコンテキストを渡す
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class WebAppContextSetupTest {
    private final MockMvc mvc;
    private final ReviewScheduleService service;

    @Autowired
    WebAppContextSetupTest(WebApplicationContext wac, ReviewScheduleService service) {
        this.mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        this.service = service;
    }
}

// standaloneSetup：Spring のコンテキストは起動しない。Controller を new して渡す
class StandaloneSetupTest {
    @Test
    void test() throws Exception {
        ReviewScheduleService service = mock(ReviewScheduleService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ReviewScheduleController(service))
                .setControllerAdvice(new ScheduleAdvice())   // アドバイスは自分で渡す
                .build();
        mvc.perform(get("/review-schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receiptNo").value("R-0001"));
    }
}
```

**実測：`WebConfig` の設定と `@ControllerAdvice` は効くか**

`WebConfig` には、Interceptor（応答ヘッダー `X-Trace: interceptor` を足す）と、`LocalDate` を文字列で書く設定（11/17 午後の資料2節）を入れています。`ScheduleAdvice` は `@RestControllerAdvice` で、入力エラーを 400、業務例外を 409 の JSON にします [実測：verify/11-20/test-context `StandaloneSetupTest`、`WebAppContextSetupTest`、log/mvn-test.log]。

| リクエスト | `standaloneSetup(controller)` だけ | `standaloneSetup` に足したとき | `webAppContextSetup` |
|---|---|---|---|
| `GET /review-schedules/1` | 200。`"reviewDate":[2026,11,20]`、`X-Trace` なし | `addInterceptors` と `setMessageConverters` を足すと、`"2026-11-20"`、`X-Trace: interceptor` | 200。`"reviewDate":"2026-11-20"`、`X-Trace: interceptor` |
| 入力エラー（3項目とも違反） | **400、本文は空** | `setControllerAdvice` を足すと、400 の `{"code":"INVALID_INPUT","errors":[…3件…]}` | 400 の `{"code":"INVALID_INPUT","errors":[{"code":"Pattern","field":"receiptNo"},{"code":"NotNull","field":"reviewDate"},{"code":"NotBlank","field":"reviewer"}]}` |
| 業務例外（担当者が不在） | **`mvc.perform` が `NestedServletException` を投げた**（原因は `ReviewerUnavailableException`） | `setControllerAdvice` を足すと、409 の `{"code":"REVIEWER_UNAVAILABLE","reviewer":"tanaka"}` | 409（同じ本文） |

- `standaloneSetup` は、`WebConfig` を読みません。
  - 中で、`WebMvcConfigurationSupport` を継承した専用の設定を作ります [ソース：v5.3.20 StandaloneMockMvcBuilder.java L461-462](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.java#L461-L462)。
  - そこに入るのは、ビルダーに渡した Controller とアドバイスだけです [ソース：同 L390-396](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.java#L390-L396)。
- `@ControllerAdvice` について、Javadoc は次のように説明しています [一次情報：StandaloneMockMvcBuilder#setControllerAdvice](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html#setControllerAdvice-java.lang.Object...-)。
  - ふつうは、Bean として登録されていれば自動で見つかる。
  - `standaloneSetup` は Spring の設定を読まないので、`setControllerAdvice` で明示的に登録する必要がある。
- `setControllerAdvice` を書かないときの入力エラーは、400 で本文が空でした。
  - これは Spring MVC の既定の例外処理（`DefaultHandlerExceptionResolver`）が、`MethodArgumentNotValidException` を `sendError(400)` にしたためです [ソース：v5.3.20 DefaultHandlerExceptionResolver.java L212-214](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L212-L214)、[同 L456-461](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L456-L461)。
  - 業務例外は、どの例外処理も拾わないので、`mvc.perform` から例外として出てきました（11/18 午前の資料と同じ）。
- メッセージコンバーターは、`setMessageConverters` で何も渡さなければ、既定のものが使われます [一次情報：StandaloneMockMvcBuilder#setMessageConverters](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html#setMessageConverters-org.springframework.http.converter.HttpMessageConverter...-)。そのため、`LocalDate` は既定の配列で出ました（11/17 午後の資料2節）。
- `standaloneSetup` の `addInterceptors` は、すべてのリクエストに掛かります [一次情報：StandaloneMockMvcBuilder#addInterceptors](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html#addInterceptors-org.springframework.web.servlet.HandlerInterceptor...-)。`WebConfig` のようにパスを絞るには、`addMappedInterceptors(String[] pathPatterns, ...)` を使います [一次情報：StandaloneMockMvcBuilder#addMappedInterceptors](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html#addMappedInterceptors-java.lang.String:A-org.springframework.web.servlet.HandlerInterceptor...-)。どちらにしても、`WebConfig` に書いた登録を、テストにもう一度書き写すことになります。

**Servlet Filter は、どちらのセットアップでも自分で足す**

`addFilters` で登録した Filter は、`spring-test` の `MockFilterChain` を通して呼ばれ、最後の Filter が `DispatcherServlet` に渡します [一次情報：Testing「Filter Registrations」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#spring-mvc-test-server-filters)。`AppInitializer#getServletFilters` に書いた Filter は、`webAppContextSetup` でも使われません。11/18 は、同じ Filter を同じ順番で `addFilters` に入れ、登録した順に呼ばれることを確かめました（11/18 午後の資料1節、[実測：verify/11-18/mvc-advice `Mvc.build`、README の「呼び出し順」]）。

**使い分け**

リファレンスの「Which setup option should you use?」の要点です [一次情報：Testing「Setup Choices」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#spring-mvc-test-server-setup-options)。

- `webAppContextSetup`
  - 実際の Spring MVC の設定を読むので、より完全な結合テストになる。
  - 読み込んだ設定はキャッシュされるので、テストが増えても速い。
  - Service をモックの Bean にすれば、Web 層に絞ったテストもできる（4節）。
- `standaloneSetup`
  - 単体テストに近い。Controller を1つずつテストし、依存はモックを手で渡す。Spring の設定を読まない。
  - 特定の挙動を確かめる、その場かぎりのテストや、不具合の調査にも便利。
- `standaloneSetup` を使うなら、Spring MVC の設定を確かめるために、別に `webAppContextSetup` のテストが要る。すべてを `webAppContextSetup` で書く方法もある。

実測と合わせると、次のように使い分けます。

- **`@ControllerAdvice`・Interceptor・JSON の設定を含めた応答**（現場で画面に返る応答）を確かめたいときは、`webAppContextSetup` を使います。`standaloneSetup` では、これらを自分で足さない限り、本番と違う応答になります（上の表）。
- **Controller の分岐だけ**を確かめたいときは、`standaloneSetup` でも書けます。ただし、`WebConfig` と同じ設定をビルダーに書き写すと、本番の設定とずれる心配が出てきます。

### 間違えやすい点

- **`standaloneSetup` でアドバイスを渡し忘れても、入力エラーは 400 になります。** ステータスだけを見るテストでは、アドバイスが効いていないことに気づけません。本文（`jsonPath("$.code")` など）まで確かめます。
- **`jsonPath(...).value(...)` は、`hamcrest` がないとコンパイルできません。** `value(Object)` には、hamcrest の `Matcher` を受け取る多重定義があります [ソース：v5.3.20 JsonPathResultMatchers.java L86](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/web/servlet/result/JsonPathResultMatchers.java#L86)、[同 L110](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/test/web/servlet/result/JsonPathResultMatchers.java#L110)。`spring-test` 5.3.20 の pom には `spring-core` しか書かれていません [一次情報：spring-test-5.3.20.pom](https://repo1.maven.org/maven2/org/springframework/spring-test/5.3.20/spring-test-5.3.20.pom)。そのため、`json-path` と `hamcrest` は自分で足します [実測：verify/11-20/test-context log/mvn-test-without-hamcrest.log]。
  ```
  [ERROR] .../StandaloneSetupTest.java:[62,28] org.hamcrest.Matcherにアクセスできません
  ```

### 確認問題

**Q3-1.** `standaloneSetup(new ReviewScheduleController(service)).build()` で、入力エラーのテストを書きました。`status().isBadRequest()` は通りましたが、`jsonPath("$.code").value("INVALID_INPUT")` は失敗しました。なぜですか。

**Q3-2.** 本番では `LocalDate` が `"2026-11-20"` で返るのに、テストでは `[2026,11,20]` になりました。テストはどちらのセットアップで書かれていると考えられますか。

### 解答

**A3-1.** `standaloneSetup` は Spring の設定を読まないので、`@ControllerAdvice` が自動では登録されません [一次情報：StandaloneMockMvcBuilder#setControllerAdvice](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html#setControllerAdvice-java.lang.Object...-)。400 は Spring MVC の既定の例外処理が返したもので、本文は空です [実測：verify/11-20/test-context `StandaloneSetupTest#入力エラー_アドバイスを渡さないと400だが本文は空`]。`.setControllerAdvice(new ScheduleAdvice())` を足すか、`webAppContextSetup` で書きます。

**A3-2.** `standaloneSetup` です。日付の書き方は `WebConfig` で設定していて、`standaloneSetup` は `WebConfig` を読みません [実測：verify/11-20/test-context `StandaloneSetupTest#正常系_WebConfigのInterceptorと日付の設定は効かない`]。`webAppContextSetup` なら、本番と同じ `"2026-11-20"` になります [実測：同 `WebAppContextSetupTest#正常系_WebConfigのInterceptorと日付の設定が効く`]。

---

## 4. Spring のテストで Mockito のモックを Bean にする

### 何のための仕組みか

`webAppContextSetup` で Controller をテストするとき、Service（その先の DB や外部 API）までは動かしたくないことがあります。そのときは、Service を Mockito のモックにして、コンテキストに Bean として入れます。

Boot を使わない現場では、モックを返す `@Bean` メソッドを、テスト用の設定クラスに自分で書きます（0節）。リファレンスの「Setup Choices」にも、モックの Service を Spring の設定で宣言する例があります（XML で `Mockito.mock` を呼ぶ例）[一次情報：Testing「Setup Choices」](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html#spring-mvc-test-server-setup-options)。

### 構文とルール

```java
@Configuration
public class MockServiceConfig {

    @Bean
    public ReviewScheduleService reviewScheduleService() {
        return Mockito.mock(ReviewScheduleService.class);
    }
}

@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })   // RootConfig の代わりに MockServiceConfig
class WebAppContextSetupTest {
    // コンストラクタで WebApplicationContext と ReviewScheduleService（モック）を受け取る（3節）

    @BeforeEach
    void stub() {
        when(service.find(1L)).thenReturn(Optional.of(new ReviewSchedule(1L, "R-0001", LocalDate.of(2026, 11, 20), "sato")));
    }

    @AfterEach
    void resetMock() {
        Mockito.reset(service);   // 自分で戻す
    }
}
```

- `RootConfig`（本物の Service を走査する）の代わりに `MockServiceConfig` を並べると、Controller にはモックが注入されます。
- **このモックはコンテキストの Bean なので、2節のキャッシュの対象です。** 同じ設定のテストクラスどうしで、同じモックのインスタンスが共有されます。

**実測：reset しないと、スタブと呼び出しの記録が次のテストクラスに残る**

同じ設定（`MockServiceConfig` ＋ `WebConfig`）の3つのクラスを、M01 → M02 → M03 の順に動かしました [実測：verify/11-20/test-context `mock.M01StubTest`〜`M03ResetTest`、log/mvn-test.log]。

| クラス | やったこと | 結果 |
|---|---|---|
| M01 | `find(1L)` をスタブし、`GET /review-schedules/1`。reset しない | 200 |
| M02 | **スタブを書かずに**同じ `GET` | **200。M01 のスタブの値が返った**。M02 が何もしないうちに、`[reviewScheduleService.find(1L);]`（M01 の呼び出し）が記録されていた |
| M03 | `@BeforeEach` で `Mockito.reset(service)` してから同じ `GET` | 404。呼び出しの記録も空になった |

```
[mock] M02 のモック=910889057、M02 が何もしないうちに記録されている呼び出し=[reviewScheduleService.find(1L);]
[M02 GET（スタブなし）] status=200, X-Trace=interceptor, resolvedException=null, body={"id":1,"receiptNo":"R-0001","reviewDate":"2026-11-20","reviewer":"sato"}
[M03 GET（reset 後）] status=404, X-Trace=interceptor, resolvedException=null, body=
```

M03 の 404 は、スタブしていない `find` が `Optional.empty()` を返したためです（11/19 午後の資料2節）。

- Mockito の Javadoc は、`reset()` を「ふつうは使わない」としています。そのうえで、**`reset()` を用意した唯一の理由は、コンテナが注入したモックを扱えるようにするため**だと書いています [一次情報：Mockito 4.5.1 Javadoc 17. Resetting mocks](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#17)。Spring のコンテキストに入れたモックは、この場合に当たります。

### 間違えやすい点

- **reset を忘れると、テストクラスの実行順で結果が変わります。** M02 は、単独で動かせば 404 になるはずのテストです。ほかのテストの後に動いたときだけ 200 になりました。こういうテストは、IDE で1クラスだけ動かすと通るのに、`mvn test` で全部動かすと落ちる（またはその逆）、という形で見つかります。
- **`verify` の回数も、前のテストクラスの呼び出しを数えてしまいます。** M02 の時点で、M01 の呼び出しが記録されていました。
- reset は `@AfterEach`（後片付け）か `@BeforeEach`（念のため）に書きます。`@DirtiesContext` でコンテキストごと捨てる方法もありますが、その場合は次のテストでコンテキストを作り直すので遅くなります（2節の C09）。

### 確認問題

**Q4-1.** 次の2つのテストクラスは、どちらも `@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })` です。A は `when(service.find(1L)).thenReturn(...)` を書き、B は何もスタブしません。B で `verify(service, never()).find(anyLong())` と書いたら通りますか。どちらも reset は書いていません。

**Q4-2.** `MockServiceConfig` を使ったテストクラスで、モックを reset する場所として、`@AfterEach` と `@AfterAll` のどちらが適切ですか。

### 解答

**A4-1.** A が先に動いていれば、通りません。2つのクラスは同じキーなので、同じコンテキスト（同じモック）を使います。A の `find(1L)` の呼び出しが記録に残っているため、`never()` が失敗します [実測：verify/11-20/test-context `M02NoStubTest`（M01 の呼び出しが記録されていた）]。

**A4-2.** `@AfterEach` です。同じクラスの中でも、テストメソッドどうしでモックは共有されます。`WebAppContextSetupTest` の4つのテストメソッドは、すべて同じコンテキスト（1967434886）をキャッシュから受け取っていました [実測：verify/11-20/test-context log/mvn-test.log の `Retrieved ApplicationContext [1967434886]`]。`@AfterAll` だと、同じクラスの前のテストメソッドのスタブが、次のテストメソッドに残ります。verify の `WebAppContextSetupTest` は `@AfterEach` で reset しています [実測：verify/11-20/test-context `WebAppContextSetupTest`]。

---

## 5. 既存のテストクラスの読み方

既存のテストクラスを開いたら、次の順に見ると、何が起動しているかを言えます。

| 順 | 見る所 | 分かること | 節 |
|---|---|---|---|
| 1 | クラスに付いたアノテーション（**親クラスのものも**） | `@SpringJUnitConfig`・`@SpringJUnitWebConfig`・`@ExtendWith(SpringExtension.class)` ＋ `@ContextConfiguration` があれば、Spring のコンテキストを起動する。どれもなければ、Spring を使わないテスト（11/19 の形、または `standaloneSetup`） | 1 |
| 2 | 設定クラスの一覧 | 何が Bean になるか。`RootConfig` があれば本物の Service、テスト用の設定クラスがあれば、その中身（モックなど） | 1、4 |
| 3 | `Web` が付くか（`@SpringJUnitWebConfig`・`@WebAppConfiguration`） | `WebApplicationContext` か。`@EnableWebMvc` の設定を読むには必要 | 1 |
| 4 | `@ContextHierarchy` | 親子の2階層か（本番の Root ← Servlet と同じ形） | 2 |
| 5 | `@ActiveProfiles`・`@TestPropertySource`・`@DirtiesContext` | 別のコンテキストになるか、使った後に捨てるか | 2 |
| 6 | `MockMvcBuilders.…Setup` | `webAppContextSetup` なら `WebConfig` の設定込み。`standaloneSetup` なら、ビルダーに渡したもの（`setControllerAdvice`・`addInterceptors`・`setMessageConverters`）だけ | 3 |
| 7 | `addFilters` | 本番の Filter を、同じ順番で通しているか | 3 |
| 8 | モックの Bean と reset | テスト用の設定クラスでモックを Bean にしていたら、reset しているか | 4 |
| 9 | Boot のアノテーション | 0節の表のものがあれば、現場の構成では動かない | 0 |

**例：`WebAppContextSetupTest` を読む**

```java
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class WebAppContextSetupTest {
    @Autowired
    WebAppContextSetupTest(WebApplicationContext wac, ReviewScheduleService service) {
        this.mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ...
    }
    @AfterEach void resetMock() { reset(service); }
}
```

- 1・3：`@SpringJUnitWebConfig` なので、`GenericWebApplicationContext` を1つ起動します（階層なし）。
- 2：`MockServiceConfig` があるので、Service はモックです。`WebConfig` があるので、Controller・`ScheduleAdvice`・Interceptor・日付の設定が入ります。`RootConfig` はないので、本物の Service は起動しません。
- 6：`webAppContextSetup` なので、`WebConfig` の設定込みで応答が返ります。
- 7：`addFilters` がないので、Servlet Filter は通りません。
- 8：`@AfterEach` で reset しているので、モックの状態は次のテストに残りません。
- 同じ設定の `M01`〜`M03` とコンテキストを共有します（2節の表の最後の行と同じキー）。

### 確認問題

**Q5-1.** 次のテストクラスは、何を起動して、何を確かめられますか。確かめられないことは何ですか。

```java
class ReviewScheduleControllerTest {
    private final ReviewScheduleService service = mock(ReviewScheduleService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ReviewScheduleController(service)).build();
}
```

### 解答

**A5-1.**

- 起動するもの：Spring のコンテキストは起動しません（Spring のアノテーションがない）。`standaloneSetup` が、`ReviewScheduleController` だけを持つ MVC の最小限の部品を組み立てます [一次情報：MockMvcBuilders#standaloneSetup](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/MockMvcBuilders.html#standaloneSetup-java.lang.Object...-)。
- 確かめられること：Controller の分岐（Service の戻り値に応じたステータスコードなど）。
- 確かめられないこと [実測：verify/11-20/test-context `StandaloneSetupTest`]。
  - `@ControllerAdvice` の応答：入力エラーは本文のない 400 になり、業務例外は `perform` から例外として出ます。
  - `WebConfig` の Interceptor と日付の設定。
  - Servlet Filter。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| JDK | 17（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0（maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1） |
| Spring Framework | 5.3.20（`spring-webmvc`、`spring-test`） |
| JUnit | 5.10.2 |
| Mockito | 4.5.1（`mockito-core`） |
| json-path ／ hamcrest | 2.6.0 ／ 2.1 |
| Jackson ／ Hibernate Validator | 2.12.6 ／ 6.2.3.Final |
| ログ | JUL。`json-path` が連れてくる `slf4j-api` 1.7.30 の出力を、`slf4j-jdk14` 1.7.30 で JUL に流した |
| テストクラスの実行順 | `junit.jupiter.testclass.order.default=org.junit.jupiter.api.ClassOrderer$ClassName`（クラス名の順）[一次情報：JUnit 5.10.2 User Guide 2.10.2 Class Order](https://docs.junit.org/5.10.2/user-guide/#writing-tests-test-execution-order-classes) |
| verify プロジェクト | `verify/11-20/test-context`（`mvn test` 27件、`-Pfailure-demo` 2件） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| 書籍が Boot を使っているか | 書籍の本文を確認していない | 書籍を読む（11/13 から継続） |
| 現場のテストで spring-test・MockMvc を使っているか、`json-path`・`hamcrest` の版 | 現場の情報がない | 現場の `pom.xml` と既存のテストクラスを見る（5節の手順） |
| 現場のログライブラリ（キャッシュのログの出し方） | 現場の情報がない | 現場の `pom.xml` とログの設定ファイルを見る |
| 現場のビルドが、テストを1つの JVM で動かしているか（キャッシュが効くか） | 現場の情報がない | 現場の `pom.xml` の surefire の設定を見る。テストのログに `Retrieved ApplicationContext` が出るかを見る |

## 参照した一次情報

- Spring Framework 5.3.20 リファレンス Testing：https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/testing.html
  - 「SpringExtension for JUnit Jupiter」「Constructor Injection」「Method Injection」「@TestConstructor」「Loading a WebApplicationContext」「Context Caching」「Setup Choices」「Filter Registrations」「MockMvc vs End-to-End Tests」
  - `docs/5.3.x`（5.3.39）と照合しました。本文は同じで、「Setup Choices」と「Defining Expectations」のコード例だけが違いました
- Spring Framework 5.3 Javadoc：
  - MockMvcBuilders：https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/MockMvcBuilders.html
  - StandaloneMockMvcBuilder：https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/test/web/servlet/setup/StandaloneMockMvcBuilder.html
- Spring Framework 5.3.20 のソース（GitHub の `v5.3.20` タグ）：
  - `spring-test`：`SpringJUnitConfig`、`SpringJUnitWebConfig`、`MergedContextConfiguration`、`ContextCache`、`DefaultContextCache`、`DefaultCacheAwareContextLoaderDelegate`、`DirtiesContext`、`StandaloneMockMvcBuilder`
  - `spring-webmvc`：`WebMvcConfigurationSupport`、`DefaultHandlerExceptionResolver`
  - `spring-jcl`：`LogAdapter`
  - `build.gradle`
- Spring Boot 3.2.0 のソース（GitHub の `v3.2.0` タグ）：0節だけで使いました
- Mockito 4.5.1 Javadoc：https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html
- JUnit 5.10.2 User Guide：https://docs.junit.org/5.10.2/user-guide/
