# 11/17（火）午前 座学資料：Spring MVC ― リクエストがメソッドの引数になるまで

午後の演習に入る前に読む資料です。この資料で確かめるのは次の3点です。

- `DispatcherServlet` がリクエストをどう受け取り、どのメソッドを呼ぶか
- 引数をどこから取り出し、どう型を変換するか
- 戻り値をどう応答に書くか

演習の API で一番多く目にするのは、「型変換に失敗した」「必須の値がない」ときの 400 です。それが何に変換されて、どんな応答になるのかを、MockMvc と Tomcat の両方で確かめます。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 書籍との違い | 3分 |
| 1 | リクエストの処理の流れ | 8分 |
| 2 | `@RequestMapping` 系 | 8分 |
| 3 | 引数の受け取り方と、型変換に失敗したときの応答 | 16分 |
| 4 | 戻り値：`ResponseEntity`、`@Controller` と `@RestController` | 10分 |

- 各節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Spring 5.3 リファレンス・Javadoc
  - `[ソース：…]`：Spring Framework 5.3.20 のソースコード（GitHub の `v5.3.20` タグ）。0節だけ Spring Boot 3.2.0 のソース
  - `[実測：verify/11-17/mvc-api …]`：MockMvc のテスト、または Docker の `study-tomcat`（Tomcat 9.0.124）に配備して curl で呼んだ結果。ログはそこからコピーしています
- 題材は「審査予定」（`/review-schedules`）です。11/17 の演習（申請の API）とは別にしています。
- リファレンスの節番号は、Spring 5.3 の [Web on Servlet Stack](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html) のものです。この URL は現在 5.3.39 の内容です。引用した文が [5.3.20 版](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html) と同じ文面であることは照合済みです。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| `@RestController` で登録・一覧・詳細・状態更新の API を作る | 2、4 |
| `@PathVariable`、`@RequestParam`、`@RequestBody`、`ResponseEntity` を使う | 3、4 |
| curl などで全 API を呼び、正常系と入力エラーの応答を確かめる | 3（入力チェックは午後の資料3節） |

---

## 0. 書籍との違い

Boot には、エラーを JSON で返すコントローラー `BasicErrorController` があります。`/error` に割り当てられ [ソース：Boot v3.2.0 BasicErrorController.java L57](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/web/servlet/error/BasicErrorController.java#L57)、`ResponseEntity<Map<String, Object>>` を返します [ソース：同 L94-95](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/web/servlet/error/BasicErrorController.java#L94-L95)。そのため、Boot で 400 を返すと、本文に JSON が入ります。

現場（Boot なし、Tomcat 9 に WAR を配備）では、この仕組みがありません。3節で見るとおり、400 の本文は Tomcat の HTML のエラーページになります [実測：verify/11-17/mvc-api log/curl.log]。書籍が Boot を使っているかは【未確認】です（11/16 の資料0節と同じ）。

---

## 1. リクエストの処理の流れ

### 何のための仕組みか

Spring MVC では、すべてのリクエストを1つのサーブレット `DispatcherServlet` が受け取ります。そこから、`@RequestMapping` を付けたメソッドへ振り分けます。どの段階で何が起きるかを知っておくと、400 や 404 の原因を探すときに、どこから見ればよいかが分かります。

### 構文とルール

リファレンスの説明は次の順です [一次情報：Web 1.1.5 Processing](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-servlet-sequence)。

1. `WebApplicationContext` をリクエストの属性に入れる
2. ロケールリゾルバー（とテーマリゾルバー）をリクエストに結び付ける
3. マルチパートなら、リクエストを包み直す
4. **合うハンドラーを探す**。見つかれば、ハンドラーに結び付いた実行チェーン（前処理・後処理・コントローラー）を実行する
5. モデルが返ればビューを描画する

ソースでは、`doDispatch` の中で次の順に呼ばれます。

| 処理 | 行 | 根拠 |
|---|---|---|
| ハンドラーを探す（`getHandler`） | L1043 | [ソース：v5.3.20 DispatcherServlet.java L1043](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1043) |
| 見つからなければ `noHandlerFound` | L1045 | [ソース：同 L1045](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1045) |
| ハンドラーアダプターでメソッドを呼ぶ（`ha.handle`） | L1067 | [ソース：同 L1067](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1067) |
| 結果（例外を含む）を処理する（`processDispatchResult`） | L1084 | [ソース：同 L1084](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1084) |

- 引数の取り出しと型変換は、手順4の「メソッドを呼ぶ」の中で行われます。ここで失敗すると、例外になります。
- その例外は、例外リゾルバーが処理します。既定では `DefaultHandlerExceptionResolver` が有効で [一次情報：DefaultHandlerExceptionResolver Javadoc](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.html)、例外の型ごとにステータスを決めます（3節の表）。
- ハンドラーが見つからないとき、既定（`throwExceptionIfNoHandlerFound = false`）では、例外を投げずに `sendError(404)` します [ソース：v5.3.20 DispatcherServlet.java L301](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L301)、[L1280-1285](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1280-L1285)。
  - Tomcat のログには `No mapping for GET /mvc/no-such` が WARNING で出ました [実測：verify/11-17/mvc-api log/tomcat.log]。

### 間違えやすい点

- 例外リゾルバーが処理した例外は、スタックトレースが出ません。Tomcat のログに出るのは、次の1行の WARNING だけでした [実測：verify/11-17/mvc-api log/tomcat.log]。

  ```
  WARNING [http-nio-8080-exec-10] org.springframework.web.servlet.handler.AbstractHandlerExceptionResolver.logException Resolved [org.springframework.web.method.annotation.MethodArgumentTypeMismatchException: Failed to convert …
  ```

  400 の原因を探すときは、この `Resolved [...]` の行を見ます。
- 例外リゾルバーが**処理しない**例外は、`DispatcherServlet` の外へ出ます（午後の資料2節の `jackson-datatype-jsr310` がないときの例）。

### 確認問題

**Q1-1.** `GET /review-schedules/abc` で 400 が返りました。Controller のメソッドの先頭にブレークポイントを置きましたが、止まりません。なぜですか。

### 解答

**A1-1.** 引数の型変換（`"abc"` → `long`）は、メソッドを呼ぶ前に行われるからです。変換に失敗した時点で例外になり、メソッドの本体は実行されません。実測でも `MethodArgumentTypeMismatchException` が例外リゾルバーで処理され、400 になりました [実測：verify/11-17/mvc-api `ArgumentTest#PathVariableの型変換に失敗すると400`]。

---

## 2. `@RequestMapping` 系

### 何のための仕組みか

「どの URL・どの HTTP メソッドのリクエストを、どのメソッドで処理するか」を宣言します。

### 構文とルール

- `@RequestMapping` は、リクエストをコントローラーのメソッドに割り当てます。HTTP メソッドごとの短縮形 `@GetMapping`・`@PostMapping`・`@PutMapping`・`@DeleteMapping`・`@PatchMapping` があります [一次情報：Web 1.3.2 Request Mapping](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-requestmapping)。
- リファレンスは、短縮形を使う理由を次のように説明しています。ほとんどのメソッドは特定の HTTP メソッドに割り当てるべきで、`@RequestMapping` は既定ですべての HTTP メソッドに合ってしまう（同節）。
- クラスに付けた `@RequestMapping` は、共通の接頭辞になります。

```java
@RestController
@RequestMapping("/review-schedules")
public class ReviewScheduleController {

    @PostMapping                 // POST /review-schedules
    public ResponseEntity<ReviewSchedule> register(@Valid @RequestBody ReviewScheduleForm form) { … }

    @GetMapping("/{id}")         // GET /review-schedules/1
    public ResponseEntity<ReviewSchedule> find(@PathVariable long id) { … }

    @GetMapping                  // GET /review-schedules?date=2026-11-20
    public List<ReviewSchedule> search(…) { … }
}
```

- パスは合うのに HTTP メソッドが合わないときは、405 になります。
  - `DefaultHandlerExceptionResolver` が `Allow` ヘッダーを付けて、`sendError(405, メッセージ)` します [ソース：v5.3.20 DefaultHandlerExceptionResolver.java L253-260](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L253-L260)。
  - 実測：`DELETE /review-schedules/1` は 405、`Allow: GET`、メッセージは `Request method 'DELETE' not supported` でした [実測：verify/11-17/mvc-api `MappingTest#許可されていないメソッドは405とAllowヘッダー`]。
- どのパスにも合わないときは、404 になります（1節）。

### 間違えやすい点

- 405 と 404 は原因が違います。
  - 405：パスは合っていて、HTTP メソッドが違う。
  - 404：パスが合っていない（クラスの `@RequestMapping` の接頭辞の書き忘れや、Tomcat のコンテキストパスの付け忘れなど）。
  - 実測の WAR は `/mvc` に配備したので、URL は `http://localhost:8080/mvc/review-schedules` です。
- クラスの `@RequestMapping("/review-schedules")` とメソッドの `@GetMapping("/{id}")` は、つながって `/review-schedules/{id}` になります。メソッド側にもう一度 `/review-schedules` を書くと、`/review-schedules/review-schedules/{id}` になります。

### 確認問題

**Q2-1.** `@PutMapping("/{id}/status")` だけを書いたメソッドに、curl で `-X POST` を付けて送りました。ステータスは何になりますか。

### 解答

**A2-1.** 405 です。パスには合うハンドラーがあり、HTTP メソッドだけが合わないからです。`Allow: PUT` が付きます。根拠は、2節の `DefaultHandlerExceptionResolver` L253-260 と、`DELETE` での実測です（この問題の `PUT` の組み合わせそのものは実測していません）。

---

## 3. 引数の受け取り方と、型変換に失敗したときの応答

### 何のための仕組みか

メソッドの引数に注釈を付けると、Spring がリクエストの中から値を取り出して渡します。

| 注釈 | 取り出す場所 | 型の変換 |
|---|---|---|
| `@PathVariable` | URL のパス（`/{id}`） | 変換サービス（`String` → `long` など） |
| `@RequestParam` | クエリ文字列・フォームのパラメーター | 同上 |
| `@RequestBody` | 本文 | `HttpMessageConverter`（JSON なら Jackson。午後の資料） |

### 構文とルール

**`@PathVariable`**

- パスの `{id}` と、引数の名前を対応させます。`String` 以外の型なら、自動で変換されます [一次情報：Web 1.3.2 URI patterns](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-requestmapping-uri-templates)。
- 単純な型（`int`、`long`、`Date` など）は、既定で変換できます [一次情報：Web 1.3.3 Type Conversion](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-typeconversion)。
- 引数名で対応させるには、引数名がクラスファイルに残っている必要があります。これは 11/16 午前の資料1節（`@annotation(rule)` の `rule`）と同じ仕組みです。

**`@RequestParam`**

- リファレンスの説明は次のとおりです [一次情報：Web 1.3.3 @RequestParam](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-requestparam)。
  - 既定では必須
  - 任意にするには `required = false` を指定するか、`java.util.Optional` で受け取る
  - `String` 以外の型なら、自動で変換される
- `defaultValue` を指定すると、パラメーターがないときにその値を使います。

```java
@GetMapping
public List<ReviewSchedule> search(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) String reviewer,
        @RequestParam(defaultValue = "20") int limit) { … }
```

- 実測の結果は次のとおりです [実測：verify/11-17/mvc-api `ArgumentTest#RequestParamで受け取る_任意の引数と既定値`]。
  - `?date=2026-11-20` だけ：2件
  - `&reviewer=sato` を足す：1件
  - `&limit=1` を足す：1件

**`@RequestBody`**

- 本文を `HttpMessageConverter` で読み、オブジェクトにします [一次情報：Web 1.3.3 @RequestBody](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-requestbody)。JSON の変換と入力チェックは、午後の資料で扱います。

**失敗したときの応答**

どれも `DefaultHandlerExceptionResolver` が `sendError` でステータスを決めます。本文は書きません。

| 失敗 | 例外 | ステータス | `sendError` のメッセージ | 根拠（v5.3.20 DefaultHandlerExceptionResolver.java） |
|---|---|---|---|---|
| `@PathVariable`・`@RequestParam` の型変換 | `MethodArgumentTypeMismatchException`（`TypeMismatchException` の子。[ソース：v5.3.20 MethodArgumentTypeMismatchException.java L32](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/method/annotation/MethodArgumentTypeMismatchException.java#L32)） | 400 | なし | [L398-401](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L398-L401) |
| 必須の `@RequestParam` がない | `MissingServletRequestParameterException` | 400 | あり | [L343-346](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L343-L346) |
| 本文を読めない（壊れた JSON など） | `HttpMessageNotReadableException` | 400 | なし | [L418-421](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L418-L421) |
| `Content-Type` に合うコンバーターがない | `HttpMediaTypeNotSupportedException` | 415 | なし | [L277-287](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L277-L287) |

例外の型による振り分けは、[L172-230](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L172-L230) にあります。

実測の結果は次のとおりです。

| リクエスト | MockMvc（[実測：verify/11-17/mvc-api `ArgumentTest`・`JsonTest`]） | Tomcat + curl（[実測：verify/11-17/mvc-api log/curl.log]） |
|---|---|---|
| `GET /review-schedules/abc` | 400、`MethodArgumentTypeMismatchException`（`NumberFormatException: For input string: "abc"`） | 400、HTML のエラーページ。`Message` 行なし |
| `GET /review-schedules`（`date` なし） | 400、`MissingServletRequestParameterException` | 400、HTML の `Message` は `Required request parameter &#39;date&#39; for method parameter type LocalDate is not present` |
| `GET /review-schedules?date=2026/11/20` | 400、`MethodArgumentTypeMismatchException`（`Parse attempt failed for value [2026/11/20]`） | 400、HTML。`Message` 行なし |
| 壊れた JSON の POST | 400、`HttpMessageNotReadableException` | 400、HTML。`Message` 行なし |
| `Content-Type: text/plain` の POST | 415、`HttpMediaTypeNotSupportedException` | 415、HTML |

- 本文は、MockMvc ではどれも空でした。Tomcat では、Tomcat が作る HTML のエラーページ（`Content-Type: text/html;charset=utf-8`）になりました。
- **JSON の API なのに、エラーのときだけ HTML が返ります。** リファレンスにも、エラーの詳細を本文に入れることを Spring は自動では行わないとあります。理由は、その表し方がアプリケーションごとに違うためです [一次情報：Web 1.3.6 REST API exceptions](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-rest-exceptions)。JSON で返すには `@ExceptionHandler`・`@ControllerAdvice` を使います。これは 11/18 に扱います。

### 間違えやすい点

**`@DateTimeFormat` を付けない `LocalDate` は、ロケールで受け付ける形式が変わる**

`@RequestParam LocalDate date` とだけ書いた場合の実測です [実測：verify/11-17/mvc-api `ArgumentTest#DateTimeFormatなしのLocalDate`]。

| ロケール | `2026-11-20` | `2026/11/20` | `26/11/20` | `11/20/26` |
|---|---|---|---|---|
| MockMvc の既定（英語） | 400 | 400 | 400 | **200** |
| `ja_JP` | （未実測） | **200** | （未実測） | 400 |

理由は次のとおりです。

- `@DateTimeFormat` がないときに使われる書式は `DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)` です。名前のとおりロケールに依存します [ソース：v5.3.20 DateTimeFormatterRegistrar.java L203-217](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-context/src/main/java/org/springframework/format/datetime/standard/DateTimeFormatterRegistrar.java#L203-L217)。
- 変換のときには `LocaleContextHolder.getLocale()` のロケールが渡されます [ソース：v5.3.20 FormattingConversionService.java L217](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-context/src/main/java/org/springframework/format/support/FormattingConversionService.java#L217)。
- そのロケールは、既定のロケールリゾルバー `AcceptHeaderLocaleResolver` がリクエストから決めます [ソース：v5.3.20 DispatcherServlet.properties L5](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/resources/org/springframework/web/servlet/DispatcherServlet.properties#L5)。
- MockMvc のリクエストは、既定で `Locale.ENGLISH` です [ソース：v5.3.20 MockHttpServletRequest.java L331](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/mock/web/MockHttpServletRequest.java#L331)。

つまり、**ブラウザ（`Accept-Language`）によって通る日付が変わります。** API では `@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)` を付けて、`2026-11-20` に固定します。

Tomcat 上で `Accept-Language` を付けずに呼んだときのロケールは【未確認】です（実測していません）。

**`@PathVariable` の型を `long` にすると、数字以外は Controller に届く前に 400 になる**

これは不具合ではなく、意図どおりの動きです（Q1-1）。

### 確認問題

**Q3-1.** 一覧 API に `@RequestParam String status` を追加しました。画面からは `status` を送らないことがあります。何が起き、どう直しますか。

**Q3-2.** `GET /review-schedules?date=2026-11-20&limit=abc` は何になりますか。

**Q3-3.** curl で 400 が返りました。原因が「必須パラメーターがない」のか「型変換の失敗」なのかを、どこで見分けますか。

### 解答

**A3-1.** `status` を送らないと 400（`MissingServletRequestParameterException`）になります。`@RequestParam` は既定で必須だからです。直し方は次のどちらかです [一次情報：Web 1.3.3 @RequestParam](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-requestparam)。

- `required = false` にする（値は `null`）
- `Optional<String>` で受け取る

既定値があるなら `defaultValue` も使えます。

**A3-2.** 400 です。`limit` は `int` なので、`"abc"` の型変換に失敗し、`TypeMismatchException` として扱われます（3節の表）。`defaultValue` は、パラメーターがないときに使われる値です。変換に失敗した値の代わりにはなりません。

`limit=abc` の組み合わせそのものは実測していません。根拠は、`DefaultHandlerExceptionResolver` L398-401 と、`date`・`id` の型変換の失敗での実測です。

**A3-3.** 次の2か所で見分けます。

- Tomcat のログの `Resolved [...]` の行に、例外のクラス名が出ます（1節）。
- 必須パラメーターがないときだけは、HTML のエラーページの `Message` 行にも理由が出ます [実測：verify/11-17/mvc-api log/curl.log]。

型変換の失敗では `Message` 行が出ないので、ログを見ます。

---

## 4. 戻り値：`ResponseEntity`、`@Controller` と `@RestController`

### 何のための仕組みか

メソッドの戻り値を、本文として書くのか、ビュー（JSP など）の名前として扱うのかを決めます。本文として書く場合に、ステータスやヘッダーまで決めたいときは `ResponseEntity` を使います。

### 構文とルール

- `@ResponseBody` をメソッドに付けると、戻り値が `HttpMessageConverter` で本文に書かれます。クラスに付けると、全メソッドに引き継がれます [一次情報：Web 1.3.3 @ResponseBody](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-responsebody)。
- `@RestController` は、`@Controller` と `@ResponseBody` を合成した注釈です。リファレンスの説明は「全メソッドが型レベルの `@ResponseBody` を引き継ぎ、ビューの解決と HTML テンプレートでの描画ではなく、本文に直接書く」です [一次情報：Web 1.3.1 Declaration](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-controller)。
  - ソースでも、`@RestController` 自身に `@Controller` と `@ResponseBody` が付いています [ソース：v5.3.20 RestController.java L48-50](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/bind/annotation/RestController.java#L48-L50)。
- `ResponseEntity` は、`@ResponseBody` にステータスとヘッダーを加えたものです [一次情報：Web 1.3.3 ResponseEntity](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-responseentity)。

```java
@PostMapping
public ResponseEntity<ReviewSchedule> register(@Valid @RequestBody ReviewScheduleForm form) {
    ReviewSchedule created = service.register(form);
    return ResponseEntity.created(URI.create("/review-schedules/" + created.id())).body(created);  // 201 + Location
}

@GetMapping("/{id}")
public ResponseEntity<ReviewSchedule> find(@PathVariable long id) {
    return service.find(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());   // 200 か 404
}
```

実測の結果は次のとおりです。

| 戻り値 | 結果 |
|---|---|
| `created(...)` | 201、`Location: /review-schedules/1`、本文は JSON [実測：verify/11-17/mvc-api `JsonTest#登録すると201とLocation…`、log/curl.log] |
| `notFound().build()` | 404。本文も `Content-Type` もありません。Tomcat の HTML のエラーページにもなりませんでした。`sendError` ではなく、ステータスを設定しただけだからです（例外リゾルバーは通らない） [実測：verify/11-17/mvc-api log/curl.log] |

### 間違えやすい点

**`@Controller` で `@ResponseBody` を付け忘れると、戻り値の文字列がビュー名になる**

`"count=3"` を返すメソッドの実測です。

- MockMvc：本文は空で、`forwardedUrl=count=3` でした [実測：verify/11-17/mvc-api `MappingTest#ControllerでResponseBodyを付け忘れると…`]。
- Tomcat：404 でした。ログは `No mapping for GET /mvc/legacy/count=3` です [実測：verify/11-17/mvc-api log/tomcat.log]。

ビューリゾルバーを何も設定していないと、`@EnableWebMvc` が `InternalResourceViewResolver` を足します [ソース：v5.3.20 WebMvcConfigurationSupport.java L1122-1140](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/config/annotation/WebMvcConfigurationSupport.java#L1122-L1140)。そのため、ビュー名 `count=3` へのフォワードが起き、それが `DispatcherServlet` に戻ってきて、マッピングがありませんでした。

**API で「404 なのに何もログが出ない」のは、`ResponseEntity.notFound()` か、`@ResponseBody` の付け忘れかを疑う**

前者はログが出ません。後者は `No mapping for …` が出ます。

**`String` を `@ResponseBody` で返すと、日本語が化ける**

`String` は `StringHttpMessageConverter` が書きます。このコンバーターの既定の文字コードは ISO-8859-1 です [ソース：v5.3.20 StringHttpMessageConverter.java L51](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/http/converter/StringHttpMessageConverter.java#L51)。

`"件数=3"` を返すと、`text/plain;charset=ISO-8859-1` で、バイト列は `3f 3f 3d 33`（`??=3`）でした [実測：verify/11-17/mvc-api `MappingTest#日本語の文字列はISO_8859_1で書かれる`、log/curl.log]。API では、`String` ではなく record などを返して JSON にします。JSON は文字コードが違います（午後の資料1節）。

**`Location` に書いた値は、そのまま出る**

`URI.create("/review-schedules/1")` と書くと、Tomcat 上でも `Location: /review-schedules/1` でした。コンテキストパス `/mvc` は付きません [実測：verify/11-17/mvc-api log/curl.log]。

### 確認問題

**Q4-1.** 状態更新の API を作ります。更新できたら 200 と更新後の内容、対象がなければ 404 を返したいとします。戻り値の型は何にしますか。

**Q4-2.** `@Controller` のクラスに API のメソッドを1つ追加したところ、curl で 404 が返りました。Tomcat のログに `No mapping for GET /mvc/…` が出ています。パスの書き間違い以外に、何を疑いますか。

### 解答

**A4-1.** `ResponseEntity<更新後の型>` にします。ステータスを分けたいときに使う型です [一次情報：Web 1.3.3 ResponseEntity](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html#mvc-ann-responseentity)。

- 見つかったら `ResponseEntity.ok(更新後)`
- 見つからなければ `ResponseEntity.notFound().build()`

`notFound().build()` は、本文なしの 404 です [実測：verify/11-17/mvc-api log/curl.log]。

**A4-2.** `@ResponseBody` の付け忘れを疑います。付け忘れると、戻り値の文字列がビュー名として扱われ、そこへのフォワードが `No mapping` になります（4節）。ログに出る URL が「戻り値の文字列」になっていれば、これが原因です。`@RestController` にすれば、全メソッドに `@ResponseBody` が付きます。

---

## 実測した環境

| 項目 | バージョン |
|---|---|
| JDK | Temurin 17.0.20.1（テスト）、17.0.21.1+2（`study-tomcat`） |
| Maven | 3.10.0（maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1、maven-war-plugin 3.5.1） |
| Spring Framework | 5.3.20（`spring-framework-bom`） |
| Jackson | 2.12.6（`jackson-bom`） |
| Hibernate Validator | 6.2.3.Final |
| JUnit | 5.10.2（`junit-bom`） |
| Tomcat | 9.0.124（`tomcat:9.0-jdk17-temurin`、コンテナ `study-tomcat`） |
| OS | Windows 11 |
| 実測日 | 2026-11-24 |

実行のしかたとログは、`verify/11-17/mvc-api/README.md` にあります。

## 【未確認】の一覧

| 事項 | 理由 | 確かめ方 |
|---|---|---|
| 書籍が Boot を使っているか、本文の記述 | 書籍の本文を確認していない | 書籍の該当章を読む（11/13 から継続） |
| Tomcat 上で `Accept-Language` を付けないときに、`@DateTimeFormat` のない `LocalDate` が受け付ける形式 | 実測していない | `curl` で `Accept-Language` の有無を変えて `/review-schedules/plain-date` を呼ぶ |
| 現場の API がエラーのときに返す本文の形 | 現場の情報がない（11/18 の `@ControllerAdvice` で扱う） | 現場のコードの `@ExceptionHandler`・`@ControllerAdvice` を探す |

## 参照した一次情報

- Spring Framework 5.3 リファレンス Web on Servlet Stack（1.1.5、1.3.1、1.3.2、1.3.3、1.3.6）
  - https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/web.html
  - 引用した文は 5.3.20 版（https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html）と照合済み
- Spring Framework 5.3 Javadoc：[DefaultHandlerExceptionResolver](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.html)
- Spring Framework 5.3.20 ソース（GitHub `v5.3.20` タグ）：`DispatcherServlet`、`DispatcherServlet.properties`、`DefaultHandlerExceptionResolver`、`RestController`、`WebMvcConfigurationSupport`、`StringHttpMessageConverter`、`DateTimeFormatterRegistrar`、`FormattingConversionService`、`MockHttpServletRequest`
  - https://github.com/spring-projects/spring-framework/tree/v5.3.20
- Spring Boot 3.2.0 ソース（書籍との違いの節のみ）：`BasicErrorController`
  - https://github.com/spring-projects/spring-boot/tree/v3.2.0
