# 11/18（水）午前 座学資料：例外処理と Interceptor・Filter

午前の演習に入る前に読む資料です。この資料で確かめるのは次の3点です。

- 例外が起きたとき、**どのハンドラーが拾うか**
- Filter・Interceptor・Controller・例外ハンドラーが、**どの順番で呼ばれるか**
- CORS と文字コードの設定が、どこで効くか

11/17 の API では、エラーのときの応答は Tomcat の HTML エラーページか、本文なしでした。今日はそれを JSON にそろえます。そのときに「どの例外が、どこで JSON にならずに漏れるか」を、MockMvc と Tomcat の両方で確かめます。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 1 | 例外リゾルバーの順番と役割 | 8分 |
| 2 | `@ExceptionHandler` と `@ControllerAdvice` | 15分 |
| 3 | Interceptor と Filter の呼ばれる順番 | 14分 |
| 4 | CORS と、文字コードの Filter | 8分 |

- 各節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Spring 5.3.20 のリファレンス
  - `[ソース：…]`：Spring Framework 5.3.20 のソースコード（GitHub の `v5.3.20` タグ）。4節の一部だけ Tomcat 9.0.124 のソース
  - `[実測：verify/11-18/mvc-advice …]`：MockMvc のテスト、または Docker の `study-tomcat`（Tomcat 9.0.124）に配備して curl で呼んだ結果。ログはそこからコピーしています
- 題材は「審査予定」（`/review-schedules`）です。11/18 の演習（申請の API）とは別にしています。業務例外は `ReviewerUnavailableException`（審査担当者が不在）です。
- リファレンスは、[5.3.20 版の Web on Servlet Stack](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html) を直接示します。
  - 11/17 までは、`docs/5.3.x`（中身は 5.3.39）の URL を示していました。今日引用する節のうち 1.1.7 と 1.11.5 は、5.3.39 で文面が変わっていたので、5.3.20 版の URL に切り替えました。
  - 1.11.5 では、5.3.39 で Interceptor をセキュリティに使うことへの注意が加わっていました。
- 現場のログライブラリ（Logback・Log4j 2 など）は分かっていません。そのため、実測では呼び出し順を `System.out` で記録しました。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| `@ControllerAdvice` と `@ExceptionHandler` で、業務例外・入力エラー・想定外の例外をそれぞれの応答に変える | 1、2 |
| リクエストごとにログを出す `HandlerInterceptor` と、文字コードなどを扱う Servlet Filter を入れ、実行順を確かめる | 3、4 |
| 例外の種類ごとに、どのハンドラーが拾うかを言える | 2 の表 |
| 1リクエストが通る順番を、自分で書いた図で説明できる | 3（午後の資料で、ソースとデバッガで追います） |

---

## 1. 例外リゾルバーの順番と役割

### 何のための仕組みか

Controller（や Interceptor）で例外が起きると、`DispatcherServlet` は**例外リゾルバー**（`HandlerExceptionResolver`）に順に渡します。どれかが処理すれば、その応答になります。どれも処理しなければ、例外は Servlet コンテナ（Tomcat）まで出て、Tomcat のエラーページになります [一次情報：Web 1.1.8 Exceptions](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-exceptionhandlers)。

> null if the exception remains unresolved, for subsequent resolvers to try, and, if the exception remains at the end, it is allowed to bubble up to the Servlet container.

### 構文とルール

`@EnableWebMvc` を付けると、次の3つがこの順で登録されます。自分で `configureHandlerExceptionResolvers` を書かなければ、この既定のままです [ソース：v5.3.20 WebMvcConfigurationSupport.java L1027-1039](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/config/annotation/WebMvcConfigurationSupport.java#L1027-L1039)、[L1075-1097](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/config/annotation/WebMvcConfigurationSupport.java#L1075-L1097)。

| 順 | リゾルバー | 処理するもの |
|---|---|---|
| 1 | `ExceptionHandlerExceptionResolver` | `@ExceptionHandler` を付けたメソッド（Controller の中、または `@ControllerAdvice` の中）を呼ぶ |
| 2 | `ResponseStatusExceptionResolver` | `@ResponseStatus` を付けた例外。`sendError` でステータスを返す |
| 3 | `DefaultHandlerExceptionResolver` | Spring MVC 自身の例外（11/17 の 400・405・415 など） |

- `DispatcherServlet` は、このリストを先頭から呼び、最初に結果を返したところで止めます。どれも返さなければ、例外をそのまま投げ直します [ソース：v5.3.20 DispatcherServlet.java L1325-1331](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1325-L1331)、[L1355](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1355)。
- `ResponseStatusExceptionResolver` は、例外のクラスに `@ResponseStatus` がなければ、原因（cause）の例外も調べます [ソース：v5.3.20 ResponseStatusExceptionResolver.java L79-86](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/annotation/ResponseStatusExceptionResolver.java#L79-L86)。`reason` があれば `sendError(status, reason)` です [ソース：同 L150-162](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/annotation/ResponseStatusExceptionResolver.java#L150-L162)。

実測では、アドバイスの対象外の Controller（`/plain/**`）で次のようになりました [実測：verify/11-18/mvc-advice log/curl.log]。

| 例外 | 応答 |
|---|---|
| `@ResponseStatus(code = LOCKED, reason = "schedule is locked")` の例外 | 423。本文は Tomcat の HTML で、`Message` は `schedule is locked` |
| `IllegalArgumentException` | 500。本文は Tomcat の HTML で、`Message` は `Request processing failed; nested exception is java.lang.IllegalArgumentException: unexpected in plain` |

### 間違えやすい点

- **アドバイスで処理した例外は、どのログにも残りません。** 実測では、業務例外（409）・想定外の例外（500）・型変換の失敗（400）のどれも、Tomcat のログに1行も出ませんでした [実測：verify/11-18/mvc-advice log/tomcat.log]。理由は次のとおりです。
  - WARNING のログを出すのは、ロガー（`warnLogger`）が設定されたリゾルバーだけです [ソース：v5.3.20 AbstractHandlerExceptionResolver.java L206-210](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/handler/AbstractHandlerExceptionResolver.java#L206-L210)。
  - 3つの既定のリゾルバーのうち、コンストラクタでそれを設定しているのは `DefaultHandlerExceptionResolver` です [ソース：v5.3.20 DefaultHandlerExceptionResolver.java L160-163](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/support/DefaultHandlerExceptionResolver.java#L160-L163)。11/17 では、このリゾルバーが型変換の失敗を処理したので、`Resolved [...]` の WARNING が出ていました。
  - 今回は、その手前の `ExceptionHandlerExceptionResolver`（`GlobalAdvice`）が処理したので、WARNING が出ませんでした。
  - `Exception` を拾うハンドラーを書くときは、そこで自分でスタックトレースをログに出します。
- どのリゾルバーも処理しなかった例外のスタックトレースは、Tomcat のコンソール（`docker logs`）ではなく、`logs/localhost.<日付>.log` に `SEVERE` で出ました [実測：verify/11-18/mvc-advice log/tomcat-localhost.log]。

  ```
  SEVERE [http-nio-8080-exec-6] org.apache.catalina.core.StandardWrapperValve.invoke Servlet.service() for servlet [dispatcher] in context with path [/advice] threw exception [Request processing failed; nested exception is java.lang.IllegalArgumentException: unexpected in plain] with root cause
  ```

### 確認問題

**Q1-1.** 業務例外のクラスに `@ResponseStatus(HttpStatus.CONFLICT)` を付け、`@ExceptionHandler` を書きませんでした。応答の本文は JSON になりますか。

### 解答

**A1-1.** なりません。`ResponseStatusExceptionResolver` は `sendError` を呼ぶだけなので、本文は Tomcat の HTML エラーページになります。実測では、423 の例外で HTML になりました [実測：verify/11-18/mvc-advice log/curl.log]（409 の組み合わせそのものは実測していません）。JSON にするには、`@ExceptionHandler` で `ResponseEntity` を返します（2節）。

---

## 2. `@ExceptionHandler` と `@ControllerAdvice`

### 何のための仕組みか

`@ExceptionHandler` を付けたメソッドは、例外を受け取って応答を返します。Controller の中に書けば、その Controller の例外だけを処理します。`@ControllerAdvice`（または `@RestControllerAdvice`）のクラスに書けば、複数の Controller の例外をまとめて処理できます [一次情報：Web 1.3.7 Controller Advice](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-ann-controller-advice)。

### 構文とルール

```java
@RestControllerAdvice(basePackages = "com.example.permit.schedule.web")
@Order(1)
public class ScheduleAdvice {

    @ExceptionHandler(ReviewerUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleUnavailable(ReviewerUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", "REVIEWER_UNAVAILABLE", "reviewer", ex.getReviewer()));
    }
}
```

- `@RestControllerAdvice` には `@ResponseBody` が付いています。戻り値は JSON などに変換されます [一次情報：Web 1.3.7](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-ann-controller-advice)。
- `basePackages` などで、対象の Controller を絞れます。

**どのメソッドが選ばれるか。** `ExceptionHandlerExceptionResolver` は、次の順に探し、最初に見つかったメソッドを呼びます [ソース：v5.3.20 ExceptionHandlerExceptionResolver.java L470-507](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ExceptionHandlerExceptionResolver.java#L470-L507)。

1. 例外を投げた **Controller 自身**の `@ExceptionHandler`（L475-487）
2. **アドバイスを順番に**見て、その Controller が対象（`basePackages` などに合う）で、合うメソッドを持つ最初のアドバイス（L495-504）

- アドバイスの順番は `@Order`（または `Ordered`）で決まります [ソース：v5.3.20 ControllerAdviceBean.java L309](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/method/ControllerAdviceBean.java#L309)。その順番のまま `LinkedHashMap` に入ります [ソース：v5.3.20 ExceptionHandlerExceptionResolver.java L112-113](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ExceptionHandlerExceptionResolver.java#L112-L113)、[L285-294](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ExceptionHandlerExceptionResolver.java#L285-L294)。
- 1つのクラスの中で複数のメソッドが合うときは、投げられた例外の型に近い（継承の段数が少ない）ものが選ばれます [ソース：v5.3.20 ExceptionHandlerMethodResolver.java L177-186](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/method/annotation/ExceptionHandlerMethodResolver.java#L177-L186)。
- 例外そのものの型で合うメソッドがなければ、**原因（cause）の型**でも探します [ソース：同 L145-152](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/method/annotation/ExceptionHandlerMethodResolver.java#L145-L152)。原因の例外も、メソッドの引数として渡せます [ソース：v5.3.20 ExceptionHandlerExceptionResolver.java L418-424](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ExceptionHandlerExceptionResolver.java#L418-L424)。

ここで大事なのは、**「型が近いか」の比較は、1つのクラスの中だけ**で行われることです。順番が先のアドバイスに `Exception` 用のメソッドがあれば、後のアドバイスの専用メソッドは使われません。`@ControllerAdvice` の Javadoc にも、そう書かれています [ソース：v5.3.20 ControllerAdvice.java L52-57](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/bind/annotation/ControllerAdvice.java#L52-L57)。

> However, a cause match on a higher-priority advice will still be preferred over any match (whether root or cause level) on a lower-priority advice bean.

**例外の種類ごとに、どこが拾うか（実測）**

アドバイスは次の2つです。`/plain/**` の Controller は、どちらの `basePackages` にも入っていません。

- `ScheduleAdvice`（`@Order(1)`）：業務例外
- `GlobalAdvice`（`@Order(2)`）：`ResponseEntityExceptionHandler` を継承し、入力エラーと `Exception` を処理

| リクエスト | 応答 | 拾ったところ |
|---|---|---|
| 業務例外 | 409（JSON） | `ScheduleAdvice` |
| 業務例外を `IllegalStateException` で包んだもの | 409（JSON） | `ScheduleAdvice`（原因の型で一致） |
| 想定外の例外（`IllegalArgumentException`） | 500（JSON） | `GlobalAdvice` の `Exception` 用 |
| Controller の中に `@ExceptionHandler(Exception.class)` がある状態で、業務例外 | 500（JSON） | **Controller の中のメソッド**（`ScheduleAdvice` ではない） |
| `@Order(0)` で `Exception` を拾うアドバイスを足し、業務例外 | 500（JSON） | **`@Order(0)` のアドバイス**（`ScheduleAdvice` ではない） |
| 入力エラー（`@Valid`） | 400（JSON） | `GlobalAdvice.handleMethodArgumentNotValid` |
| 型変換の失敗、壊れた JSON | 400、本文なし | `GlobalAdvice.handleExceptionInternal`（`ResponseEntityExceptionHandler` の既定のまま） |
| Interceptor の `preHandle` で例外 | 500（JSON） | `GlobalAdvice` の `Exception` 用 |
| マッピングのないパス | 404（Tomcat の HTML） | どこも通らない |
| Filter で例外 | 500（Tomcat の HTML） | どこも通らない（3節） |
| `basePackages` の外で想定外の例外 | 500（Tomcat の HTML） | どこも通らない |

[実測：verify/11-18/mvc-advice `ExceptionHandlingTest`、`AdviceOrderTest`、log/curl.log]

入力エラーの応答は、次のとおりでした [実測：verify/11-18/mvc-advice log/curl.log]。

```
HTTP/1.1 400
Content-Type: application/json;charset=UTF-8

{"errors":[{"field":"receiptNo","code":"Pattern"},{"field":"reviewDate","code":"NotNull"},{"field":"reviewer","code":"NotBlank"}],"code":"INVALID_INPUT"}
```

（MockMvc では `"code"` が先に出ていました。`Map.of` で作った `Map` の並び順は規定されていないので [一次情報：Java SE 17 Map Javadoc Unmodifiable Maps](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Map.html#unmodifiable)、キーの順番に頼る画面にするなら、`LinkedHashMap` か record を使います。）

**`ResponseEntityExceptionHandler` を継承する理由。** 11/17 で見た Spring MVC 自身の例外（400・405・415 など）は、既定では `DefaultHandlerExceptionResolver` が `sendError` で処理します。本文は Tomcat の HTML です。これを JSON にするために、リファレンスは `ResponseEntityExceptionHandler` を継承する方法を示しています [一次情報：Web 1.3.6 REST API exceptions](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-ann-rest-exceptions)。

> Applications that implement global exception handling with error details in the response body should consider extending ResponseEntityExceptionHandler, which provides handling for exceptions that Spring MVC raises and provides hooks to customize the response body.

- `ResponseEntityExceptionHandler` は、`MethodArgumentNotValidException`・`TypeMismatchException`・`HttpMessageNotReadableException` など15種類を、1つの `@ExceptionHandler` で受けます [ソース：v5.3.20 ResponseEntityExceptionHandler.java L106-122](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.java#L106-L122)。
- 種類ごとの `handle…` メソッドは、最後に `handleExceptionInternal` を呼びます。既定の実装は、本文を `null` のまま返します [ソース：同 L466-473](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.java#L466-L473)。
- そのため、**継承しただけでは本文は空のまま**です。実測でも、型変換の失敗は 400 で、本文も `Content-Type` もありませんでした [実測：verify/11-18/mvc-advice log/curl.log]。JSON にするには、`handleExceptionInternal`（すべてに効く）か、種類ごとのメソッドを上書きします。

### 間違えやすい点

- **型変換の失敗は、`Exception` 用のハンドラーに来ません。** 同じクラスに `@ExceptionHandler(Exception.class)` があっても、`TypeMismatchException` のほうが型が近いからです。実測でも `handleExceptionInternal` に来ました [実測：verify/11-18/mvc-advice `ExceptionHandlingTest#型変換の失敗はResponseEntityExceptionHandlerが拾う`]。逆に、`ResponseEntityExceptionHandler` を継承**しない**アドバイスに `Exception` 用だけを書くと、11/17 の 400・405 も 500 の「想定外」として返ることになります（この組み合わせは実測していません）。
- **`basePackages` を付けたアドバイスは、その外の Controller の例外を処理しません。** `/plain/**` の想定外の例外は、どこにも拾われず、Tomcat の HTML になりました。演習の Controller が `basePackages` に入っているかを確かめます。
- `@ExceptionHandler` メソッドの中で別の例外が起きると、`Failure in @ExceptionHandler …` という WARNING を出して、元の例外の処理を後ろのリゾルバーに任せます [ソース：v5.3.20 ExceptionHandlerExceptionResolver.java L430-437](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ExceptionHandlerExceptionResolver.java#L430-L437)。この場合の応答は実測していません。応答を組み立てる処理は短くしておきます。

### 確認問題

**Q2-1.** 次の2つのアドバイスがあります。`ReviewerUnavailableException` が起きたとき、応答のステータスは何ですか。

```java
@RestControllerAdvice @Order(1)
class CommonAdvice {
    @ExceptionHandler(Exception.class) ResponseEntity<?> any(Exception ex) { return ResponseEntity.status(500).build(); }
}

@RestControllerAdvice @Order(2)
class BusinessAdvice {
    @ExceptionHandler(ReviewerUnavailableException.class) ResponseEntity<?> unavailable() { return ResponseEntity.status(409).build(); }
}
```

**Q2-2.** `GlobalAdvice extends ResponseEntityExceptionHandler` を作り、`@RestControllerAdvice` を付けました。11/17 の「`/review-schedules/abc`（型変換の失敗）」の応答は、11/17 と比べて何が変わりましたか。

### 解答

**A2-1.** 500 です。アドバイスは `@Order` の順に1つずつ調べられ、合うメソッドを持つ最初のアドバイスが使われます。型の近さは、1つのアドバイスの中でしか比べません。`@Order(1)` の `CommonAdvice` の `Exception` 用が合うので、`BusinessAdvice` までは行きません。実測（`AdviceOrderTest`）でも、`@Order(0)` の `Exception` 用が `@Order(1)` の業務例外の専用メソッドより優先されました。業務例外を専用に処理したいなら、業務例外のアドバイスの順番を先にします。

**A2-2.** ステータスは 400 のままで、本文が Tomcat の HTML から「なし」に変わりました。`DefaultHandlerExceptionResolver`（`sendError`）ではなく、`ResponseEntityExceptionHandler` の `handleExceptionInternal`（本文 `null` の `ResponseEntity`）が処理したからです [実測：verify/11-18/mvc-advice log/curl.log]。あわせて、11/17 で出ていた `Resolved [...]` の WARNING も出なくなりました（1節）。

---

## 3. Interceptor と Filter の呼ばれる順番

### 何のための仕組みか

リクエストごとに共通の処理（ログ、認可、文字コードなど）を入れる場所は2つあります。

| | Servlet Filter | `HandlerInterceptor` |
|---|---|---|
| 呼ぶもの | Servlet コンテナ（Tomcat） | `DispatcherServlet` |
| 呼ばれる位置 | `DispatcherServlet` の外側 | `DispatcherServlet` の中。ハンドラーが決まった後 |
| 例外を `@ExceptionHandler` で拾えるか | 拾えない | 拾える（2節の表） |
| どのハンドラーが呼ばれるか分かるか | 分からない | `handler` 引数で分かる |

`HandlerInterceptor` の Javadoc は、細かいハンドラー単位の前処理（共通処理や認可）には Interceptor、リクエストの内容の扱い（マルチパートや GZIP など）には Filter が向いている、としています [ソース：v5.3.20 HandlerInterceptor.java L59-64](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/HandlerInterceptor.java#L59-L64)。

### 構文とルール

**Filter の登録。** `AbstractAnnotationConfigDispatcherServletInitializer` の `getServletFilters()` で返した配列が、`DispatcherServlet` に対応づけて登録されます [ソース：v5.3.20 AbstractDispatcherServletInitializer.java L99-102](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/support/AbstractDispatcherServletInitializer.java#L99-L102)、[L185-203](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/support/AbstractDispatcherServletInitializer.java#L185-L203)。

```java
@Override
protected Filter[] getServletFilters() {
    return new Filter[] { new TraceFilter(), new CharacterEncodingFilter("UTF-8", true), new FailingFilter() };
}
```

実測では、配列の順に呼ばれました（スタックトレースの下から `TraceFilter` → `CharacterEncodingFilter` → `FailingFilter`）[実測：verify/11-18/mvc-advice log/tomcat.log の `[stack:controller]`]。

**Interceptor の登録。** `WebMvcConfigurer#addInterceptors` で登録します。パスで絞ることもできます [一次情報：Web 1.11.5 Interceptors](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-config-interceptors)。

```java
@Override
public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new TraceInterceptor("A"));
    registry.addInterceptor(new TraceInterceptor("B")).addPathPatterns("/demo/**", "/review-schedules/**");
}
```

**3つのメソッドの呼ばれ方** [ソース：v5.3.20 HandlerExecutionChain.java L145-184](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/HandlerExecutionChain.java#L145-L184)

| メソッド | 順番 | 呼ばれる条件 |
|---|---|---|
| `preHandle` | 登録順（A → B） | 常に。`false` を返すと、そこで打ち切る（L148-151） |
| `postHandle` | 逆順（B → A） | ハンドラーが**例外なく**終わったときだけ |
| `afterCompletion` | 逆順（B → A） | `preHandle` が `true` を返した Interceptor だけ（`interceptorIndex` まで。L152、L175） |

`DispatcherServlet` の中では、`preHandle` → ハンドラー → `postHandle` の途中で例外が起きると、残りを飛ばして例外の処理に移ります [ソース：v5.3.20 DispatcherServlet.java L1062-1078](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1062-L1078)。

**呼び出し順（実測）。** `filter:` は一番外側の Filter（`TraceFilter`）です [実測：verify/11-18/mvc-advice log/mvn-test.log の `[calls]`、log/tomcat-per-request.log]。

```
正常に終わった
  filter:before → A.preHandle → B.preHandle → controller → B.postHandle → A.postHandle
  → B.afterCompletion ex=null → A.afterCompletion ex=null → filter:after status=200

業務例外をアドバイスが処理した
  filter:before → A.preHandle → B.preHandle → controller → handler:ScheduleAdvice
  → B.afterCompletion ex=null → A.afterCompletion ex=null → filter:after status=409

どのリゾルバーも処理しなかった（/plain/** なので B は掛からない）
  filter:before → A.preHandle → controller
  → A.afterCompletion ex=java.lang.IllegalArgumentException
  → filter:after exception=org.springframework.web.util.NestedServletException

B の preHandle が false を返した
  filter:before → A.preHandle → B.preHandle → A.afterCompletion ex=null → filter:after status=403

B の preHandle が例外を投げた
  filter:before → A.preHandle → B.preHandle → handler:GlobalAdvice（Exception 用）
  → A.afterCompletion ex=null → filter:after status=500

Filter（FailingFilter）が例外を投げた
  filter:before → failingFilter:throw → filter:after exception=java.lang.IllegalStateException
```

読み取れることは次のとおりです。

- 例外が起きると、`postHandle` は呼ばれません。
- `afterCompletion` の `ex` は、**例外をリゾルバーが処理したときは `null`**、処理しなかったときだけ元の例外です。
  - リゾルバーが処理した後は、`null` を渡して呼ぶからです [ソース：v5.3.20 DispatcherServlet.java L1161-1164](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/DispatcherServlet.java#L1161-L1164)。
  - Javadoc にも「例外リゾルバーで処理された例外は含まない」とあります [ソース：v5.3.20 HandlerInterceptor.java L145-146](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/HandlerInterceptor.java#L145-L146)。
  - したがって、`afterCompletion` で「`ex != null` ならエラーとしてログに出す」と書いても、アドバイスで処理した例外は出ません。ステータスを見るなら `response.getStatus()` を使います。
- `false` を返した・例外を投げた Interceptor 自身（B）の `afterCompletion` は呼ばれません。
- Filter で起きた例外は、Interceptor もアドバイスも通らず、Tomcat の HTML の 500 になりました。

### 間違えやすい点

- **`@ResponseBody`（`@RestController`）のメソッドでは、`postHandle` で応答を変えられません。** 本文は `HandlerAdapter` の中で書かれ、コミットされるからです [一次情報：Web 1.1.7 Interception](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-handlermapping-interceptor)。

  > Note that postHandle is less useful with @ResponseBody and ResponseEntity methods for which the response is written and committed within the HandlerAdapter and before postHandle. That means it is too late to make any changes to the response, such as adding an extra header.

  実測では、**MockMvc と Tomcat で結果が違いました**。

  | | `postHandle` での `isCommitted()` | `postHandle` で足したヘッダー |
  |---|---|---|
  | MockMvc | `true` | 応答に**付いた** |
  | Tomcat 9.0.124 | `true` | 応答に**付かなかった** |

  [実測：verify/11-18/mvc-advice log/mvn-test.log、log/curl.log]

  - Tomcat の `setHeader` は、コミット済みなら何もしません [ソース：Tomcat 9.0.124 Response.java L1389-1411](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/connector/Response.java#L1389-L1411)。
  - MockMvc の `MockHttpServletResponse#setHeader` は、コミット済みかを見ません [ソース：v5.3.20 MockHttpServletResponse.java L646-673](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-test/src/main/java/org/springframework/mock/web/MockHttpServletResponse.java#L646-L673)。

  **MockMvc のテストが通っても、Tomcat では効かない**ことがある例です。応答にヘッダーを足したいときは、リファレンスのとおり `ResponseBodyAdvice` か、`preHandle`（本文を書く前）か、Filter で行います。
- `preHandle` で `false` を返すときは、応答（ステータスや本文）を自分で書きます。`DispatcherServlet` は「Interceptor が応答を処理した」とみなして何もしません [一次情報：Web 1.1.7](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-handlermapping-interceptor)。実測では、ステータスだけ 403 にしたので、本文は空でした。
- マッピングのないパス（404）では、ハンドラーが決まらないので、Interceptor は1つも呼ばれません [実測：verify/11-18/mvc-advice `ExceptionHandlingTest#マッピングがないときはアドバイスを通らない`]。全リクエストのアクセスログを Interceptor で取ると、404 が漏れます。

### 確認問題

**Q3-1.** 「リクエストごとに、ステータスと処理時間をログに出す」Interceptor を作ります。ログを出すのは `postHandle` と `afterCompletion` のどちらがよいですか。

**Q3-2.** 次の Filter は、リクエストの処理中に例外が起きたら、エラーとしてログに出すつもりで書きました。業務例外（アドバイスが 409 にする）のときに、`catch` には入りますか。

```java
try {
    chain.doFilter(request, response);
} catch (Exception ex) {
    log.error("failed", ex);
    throw ex;
}
```

### 解答

**A3-1.** `afterCompletion` です。`postHandle` は、例外が起きると呼ばれないからです。ステータスは `response.getStatus()` で取ります。引数の `ex` は、アドバイスが処理した例外では `null` なので、`ex` を見てエラーかどうかを判断してはいけません。なお、マッピングのない 404 では Interceptor 自体が呼ばれないので、それも含めるなら Filter にします。

**A3-2.** 入りません。業務例外はアドバイスが処理し、`DispatcherServlet` の外には出ないからです。実測でも、`TraceFilter` には `filter:after status=409` が記録されました（例外ではなく、通常の戻り）。Filter の `catch` に入るのは、どのリゾルバーも処理しなかった例外（`NestedServletException` に包まれて出てくる）と、Filter 自身の例外だけです。

---

## 4. CORS と、文字コードの Filter

### 何のための仕組みか

**CORS。** Vue の画面を別のオリジン（例：`http://localhost:8081`）から配信して API（`http://localhost:8080`）を呼ぶと、ブラウザは CORS の確認をします。Spring MVC は、`HandlerMapping` の段階でこれを処理します [一次情報：Web 1.7.2 Processing](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-cors-processing)。

> Preflight requests are handled directly, while simple and actual CORS requests are intercepted, validated, and have required CORS response headers set.

**文字コード。** `CharacterEncodingFilter` は、リクエスト（と、`forceEncoding` なら応答）の文字コードを設定する Filter です [ソース：v5.3.20 CharacterEncodingFilter.java L188-199](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/filter/CharacterEncodingFilter.java#L188-L199)。

### 構文とルール

```java
@Override
public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/review-schedules/**")
            .allowedOrigins("http://localhost:8081")
            .allowedMethods("GET", "POST");
}
```

[一次情報：Web 1.7 Java Configuration](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-cors-global-java)

- プリフライト（`OPTIONS` で、`Origin` と `Access-Control-Request-Method` がある）[ソース：v5.3.20 CorsUtils.java L72-76](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/cors/CorsUtils.java#L72-L76) のときは、ハンドラーが `PreFlightHandler` に差し替えられます。
- それ以外の CORS リクエストでは、`CorsInterceptor` が Interceptor の**先頭**に入ります [ソース：v5.3.20 AbstractHandlerMapping.java L663-674](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/handler/AbstractHandlerMapping.java#L663-L674)。
- 許可しないときは、403 と本文 `Invalid CORS request` です [ソース：v5.3.20 DefaultCorsProcessor.java L103-107](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/cors/DefaultCorsProcessor.java#L103-L107)。

実測は次のとおりです [実測：verify/11-18/mvc-advice `CorsAndEncodingTest`、log/curl.log]。

| リクエスト | 応答 | 自分の Interceptor（A・B）の `preHandle` |
|---|---|---|
| プリフライト、許可したオリジン | 200、`Access-Control-Allow-Origin: http://localhost:8081`、`Access-Control-Allow-Methods: GET,POST` | 呼ばれた（`handler=PreFlightHandler`） |
| プリフライト、許可していないオリジン | 403、`Invalid CORS request` | 呼ばれた |
| プリフライト、許可していないメソッド（`DELETE`） | 403、`Invalid CORS request` | 呼ばれた（MockMvc だけで確認） |
| 実際の `GET`、許可していないオリジン | 403、`Invalid CORS request` | **呼ばれなかった** |
| CORS の設定がないパス（`/demo/ok`）への `Origin` 付き `GET` | 200。`Access-Control-Allow-Origin` は付かない | 呼ばれた |

- プリフライトでは、`PreFlightHandler` が**ハンドラーとして**動くので、自分の Interceptor は普通に呼ばれます。
- 実際のリクエストでは、先頭の `CorsInterceptor` が `false` を返すので、後ろの Interceptor は呼ばれません [ソース：v5.3.20 AbstractHandlerMapping.java L709-718](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/handler/AbstractHandlerMapping.java#L709-L718)。
- CORS の設定がないパスでは、プリフライトでなければ拒否されません（`config == null` なら `true` を返す）[ソース：v5.3.20 DefaultCorsProcessor.java L84-93](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/cors/DefaultCorsProcessor.java#L84-L93)。ただし `Access-Control-Allow-Origin` が付かないので、ブラウザが応答を捨てます [一次情報：Web 1.7.2](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#mvc-cors-processing)。

**`CharacterEncodingFilter` で `??=3` は直るか。** 11/17 で、`String` を返すと `text/plain;charset=ISO-8859-1` になり、日本語が `?` になりました。`CharacterEncodingFilter("UTF-8", true)` を入れて確かめました。

| メソッド | `Content-Type` | バイト列 |
|---|---|---|
| `"件数=3"` を返す（`produces` なし） | `text/plain;charset=ISO-8859-1` | `3f 3f 3d 33`（**直らない**） |
| `@GetMapping(path = …, produces = "text/plain;charset=UTF-8")` | `text/plain;charset=UTF-8` | `e4 bb b6 e6 95 b0 3d 33` |

[実測：verify/11-18/mvc-advice `CorsAndEncodingTest`、log/count-ja-bytes.log]

直らない理由は、Filter が先に UTF-8 を設定しても、コンバーターが後から上書きするからです。

1. `StringHttpMessageConverter` の既定の文字コードは ISO-8859-1 です [ソース：v5.3.20 StringHttpMessageConverter.java L51](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/http/converter/StringHttpMessageConverter.java#L51)。
2. 書き込み先の `Content-Type` に charset がなければ、コンバーターはこの既定の文字コードを付けます [ソース：v5.3.20 AbstractHttpMessageConverter.java L239-256](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/http/converter/AbstractHttpMessageConverter.java#L239-L256)。
3. その `Content-Type` を `setContentType` で応答に設定します [ソース：v5.3.20 ServletServerHttpResponse.java L121-123](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/http/server/ServletServerHttpResponse.java#L121-L123)。
4. Tomcat の `setContentType` は、charset 付きの値なら文字コードも変えます [ソース：Tomcat 9.0.124 Response.java L732-745](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/connector/Response.java#L732-L745)。

`produces` で charset を指定すると、手順2で既定の文字コードが使われません。

### 間違えやすい点

- **CORS の 403 は、アドバイスを通りません。** `Invalid CORS request` は `DefaultCorsProcessor` が直接書きます。エラーの本文を JSON にそろえていても、CORS の拒否だけは平文になります。
- **Filter と Interceptor のどちらにも CORS の処理を入れない。** Spring MVC の `addCorsMappings` と、自前の Filter での CORS ヘッダーを両方入れると、どちらが効いているのか分からなくなります。
  - `DefaultCorsProcessor` は、応答にすでに `Access-Control-Allow-Origin` があれば何もしません [ソース：v5.3.20 DefaultCorsProcessor.java L79-82](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/cors/DefaultCorsProcessor.java#L79-L82)。
- `CharacterEncodingFilter` がするのは、`request.setCharacterEncoding` と（`forceEncoding` なら）`response.setCharacterEncoding` を呼ぶことだけです [ソース：v5.3.20 CharacterEncodingFilter.java L188-199](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-web/src/main/java/org/springframework/web/filter/CharacterEncodingFilter.java#L188-L199)。コンバーターが charset 付きの `Content-Type` を後から設定する応答（`String` を返す場合など）には効きません。JSON（`MappingJackson2HttpMessageConverter`）は、11/17 で見たとおり、もともと UTF-8 で書かれます。
- リファレンスの 1.2.2 には、「`AbstractAnnotationConfigDispatcherServletInitializer` を使えば、すべての Filter がすべての dispatch type で登録される」とあります [一次情報：Web 1.2.2 Forwarded Headers](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html#filters-forwarded-headers)。
  - 5.3.20 のソースで登録される dispatch type は、`REQUEST`・`FORWARD`・`INCLUDE`（非同期を有効にしていれば `ASYNC` も）で、`ERROR` は含まれていません [ソース：v5.3.20 AbstractDispatcherServletInitializer.java L206-209](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-webmvc/src/main/java/org/springframework/web/servlet/support/AbstractDispatcherServletInitializer.java#L206-L209)。
  - エラーページへのディスパッチで Filter が呼ばれるかどうかは、実測していません【未確認】。

### 確認問題

**Q4-1.** 画面（`http://localhost:8081`）から `PUT /review-schedules/1` を呼ぶと、ブラウザのコンソールに CORS のエラーが出ました。サーバー側のログを見ると、自分の Interceptor の `preHandle` が呼ばれていました。どの段階で止まっていると考えられますか。設定は4節の `addCorsMappings` のとおりです。

### 解答

**A4-1.** プリフライト（`OPTIONS`）で止まっています。`PUT` は CORS-safelisted method（`GET`・`HEAD`・`POST`）ではないので [一次情報：Fetch Standard CORS-safelisted method](https://fetch.spec.whatwg.org/#cors-safelisted-method)、ブラウザはまず `Access-Control-Request-Method: PUT` を付けた `OPTIONS` を送ります。`allowedMethods` は `GET`・`POST` だけなので 403 になります。プリフライトでは、`PreFlightHandler` がハンドラーとして動くので、自分の Interceptor の `preHandle` も呼ばれます（実測の表）。ログに出たのはこの `OPTIONS` で、`PUT` 本体は送られていません。`allowedMethods` に `PUT` を加えます。なお、`PUT` での組み合わせそのものは実測していません（`DELETE` で同じ形の 403 を実測しました）。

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

実行のしかたとログは、`verify/11-18/mvc-advice/README.md` にあります。

## 【未確認】の一覧

| 事項 | 理由 | 確かめ方 |
|---|---|---|
| `@ExceptionHandler` メソッドの中で例外が起きたときの応答 | ソース（WARNING を出して後ろのリゾルバーに任せる）は確認したが、応答は実測していない | `ScheduleAdvice` の中で例外を投げ、応答と Tomcat のログを見る |
| エラーページへのディスパッチ（`ERROR`）で、`getServletFilters()` の Filter が呼ばれるか | リファレンス（1.2.2）とソース（`AbstractDispatcherServletInitializer` L206-209）が食い違っている。`web.xml` の `<error-page>` を設定した実測をしていない | `<error-page>` を設定し、`TraceFilter` の記録を見る |
| 現場のログライブラリ | 現場の情報がない（スケジュールの「現場に聞くこと」） | 現場の `pom.xml` と設定ファイル（`logback.xml` など）を見る |
| 現場の API がエラーのときに返す本文の形 | 現場の情報がない（11/17 から継続） | 現場のコードの `@ExceptionHandler`・`@ControllerAdvice` を探す |

## 参照した一次情報

- Spring Framework 5.3.20 リファレンス Web on Servlet Stack（1.1.7、1.1.8、1.2.2、1.3.6、1.3.7、1.7.2、1.7 Java Configuration、1.11.5）
  - https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/web.html
  - `docs/5.3.x`（5.3.39）と照合しました。1.1.7 は文面が少し違い、1.11.5 は 5.3.39 で注意書きが追加されていました。ほかの節は同じでした
- Spring Framework 5.3.20 ソース（GitHub `v5.3.20` タグ）：`DispatcherServlet`、`HandlerExecutionChain`、`HandlerInterceptor`、`WebMvcConfigurationSupport`、`AbstractHandlerExceptionResolver`、`DefaultHandlerExceptionResolver`、`ResponseStatusExceptionResolver`、`ExceptionHandlerExceptionResolver`、`ExceptionHandlerMethodResolver`、`ControllerAdvice`、`ControllerAdviceBean`、`ResponseEntityExceptionHandler`、`AbstractDispatcherServletInitializer`、`AbstractHandlerMapping`、`DefaultCorsProcessor`、`CorsUtils`、`CharacterEncodingFilter`、`StringHttpMessageConverter`、`AbstractHttpMessageConverter`、`ServletServerHttpResponse`、`MockHttpServletResponse`
  - https://github.com/spring-projects/spring-framework/tree/v5.3.20
- Apache Tomcat 9.0.124 ソース（GitHub `9.0.124` タグ）：`org.apache.catalina.connector.Response`
  - https://github.com/apache/tomcat/tree/9.0.124
- Java SE 17 API：[`Map`（Unmodifiable Maps）](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Map.html#unmodifiable)
- Fetch Standard：[CORS-safelisted method](https://fetch.spec.whatwg.org/#cors-safelisted-method)
