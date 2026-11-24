# 11/16（月）午前 座学資料：Spring AOP ― 11/14 のプロキシを Spring に作らせる

午前の演習に入る前に読む資料です。11/14 に `java.lang.reflect.Proxy` で手書きした「メソッドの前に割り込む」処理を、`@Aspect` で書き直します。Spring がどんなプロキシを作り、どんなときにアドバイスが動かないのかを押さえます。午後の `@Transactional` は、この仕組みの上で動いています。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 書籍との違い | 5分 |
| 1 | `@EnableAspectJAutoProxy` と `@Aspect` | 7分 |
| 2 | アドバイスの種類と実行順 | 8分 |
| 3 | ポイントカット式 | 8分 |
| 4 | プロキシの種類と `proxyTargetClass` | 10分 |
| 5 | 自己呼び出しでアドバイスが動かない理由 | 7分 |

- 各節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Spring 5.3 リファレンス・Javadoc
  - Spring のリファレンスと Javadoc は、指示書のとおり `docs/5.3.x` の URL で示しています。この URL は現在 5.3.39 の内容です。引用した節の節番号と文面は、5.3.20 版（`docs/5.3.20/…`）と同じであることを照合済みです（2026-11-24 に照合）。1節の引数名の決め方だけは、5.3.20 版の文面が違ったため、ソースを根拠に加えています。
  - `[ソース：…]`：Spring Framework 5.3.20 のソースコード（GitHub の `v5.3.20` タグ）。0節だけ Spring Boot 3.2.0 のソース
  - `[実測：verify/11-16/aop-proxy …]`：このリポジトリの `verify/` で実行した結果。ログはそこからコピーしています
- コード例の題材は 11/14 と同じ `@ReviewerOnly`（審査担当者だけが呼べるメソッド）です。演習で書き直す `@Audit`（前後のログ）ではありません。
- リファレンスの節番号は、Spring 5.3 の [Core Technologies](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html) のものです。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| `@EnableAspectJAutoProxy` と `@Aspect` を使い、11/14 の `@Audit` の処理を Spring AOP で書き直す | 1、2、3 |
| 自己呼び出しではアドバイスが効かないことを確かめる | 5 |
| デバッガで注入された Bean の実際のクラス名を見て、JDK プロキシか CGLIB かを説明できる | 4（午後の資料でも扱う） |

---

## 0. 書籍との違い

『改訂新版 Spring Framework超入門』は Spring Boot を使っていると推定していますが、本文では確かめていません【未確認】（11/13 午前の資料の0節と同じ）。Boot を使うと、次の2点が現場（Boot なし）と変わります。

| 項目 | Boot（3.2.0 のソースで確認） | 現場（Spring 5.3.20、Boot なし） |
|---|---|---|
| AOP の有効化 | `spring.aop.auto` が未指定で、AspectJ の `Advice` クラスがクラスパスにあれば、自動で `@EnableAspectJAutoProxy` が効く [ソース：Boot v3.2.0 AopAutoConfiguration.java L47-52](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/aop/AopAutoConfiguration.java#L47-L52) | **自分で `@EnableAspectJAutoProxy` を書く**。書かないと、Aspect の Bean があっても何も起きない（1節） |
| プロキシの種類の既定 | `spring.aop.proxy-target-class` が未指定なら `@EnableAspectJAutoProxy(proxyTargetClass = true)`、つまり **CGLIB** [ソース：Boot v3.2.0 AopAutoConfiguration.java L62-65](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/aop/AopAutoConfiguration.java#L62-L65) | `proxyTargetClass` の既定は `false` [一次情報：EnableAspectJAutoProxy#proxyTargetClass](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/context/annotation/EnableAspectJAutoProxy.html#proxyTargetClass--)。インターフェースのある Bean は **JDK プロキシ**になる（4節） |

**影響：** Boot の書籍のコードで「Service の実装クラスの型で注入している」箇所は、現場の構成ではそのまま動かない可能性があります。現場の構成では、JDK プロキシになった Bean を実装クラスの型で受け取ろうとすると起動エラーになります（4節）。

---

## 1. `@EnableAspectJAutoProxy` と `@Aspect`

### 何のための仕組みか

11/14 では、プロキシを `Proxy.newProxyInstance` で自分で作り、呼び出し側にそれを渡していました。Spring AOP では、**どの Bean にどの処理を割り込ませるか**を Aspect に書いておくと、Spring が Bean を作るときに自動でプロキシに包みます。これを auto-proxying と呼びます [一次情報：Core 5.4.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-aspectj-support)（"if Spring determines that a bean is advised by one or more aspects, it automatically generates a proxy for that bean"）。

### 構文とルール

必要なものは3つです。

1. **`aspectjweaver` をクラスパスに置く。** `@EnableAspectJAutoProxy` に必須です [一次情報：EnableAspectJAutoProxy](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/context/annotation/EnableAspectJAutoProxy.html)（"This feature requires the presence of aspectjweaver on the classpath."）。

   ```xml
   <dependency>
     <groupId>org.aspectj</groupId>
     <artifactId>aspectjweaver</artifactId>
     <version>1.9.7</version>
   </dependency>
   ```

   版の 1.9.7 は、Spring 5.3.20 自身のビルドで使っている版です [ソース：v5.3.20 build.gradle L54-57](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L54-L57)。JDK 17 で動くことは確かめました [実測：verify/11-16/aop-proxy `log/mvn-test.log`（19件成功）]。現場の版は【未確認】です。

2. **設定クラスに `@EnableAspectJAutoProxy` を付ける** [一次情報：Core 5.4.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-enable-aspectj-java)。

3. **Aspect のクラスを Bean にする。** `@Aspect` だけではスキャンで拾われません。`@Component` も付けます [一次情報：Core 5.4.2](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-at-aspectj)（"the @Aspect annotation is not sufficient for autodetection in the classpath. For that purpose, you need to add a separate @Component annotation"）。

11/14 の `ReviewerOnlyHandler` を Aspect で書き直すと、次のようになります。

```java
@Aspect
@Component
public class ReviewerOnlyAspect {

    private final RoleHolder roles;
    private final AdviceLog log;

    public ReviewerOnlyAspect(RoleHolder roles, AdviceLog log) {
        this.roles = roles;
        this.log = log;
    }

    @Around("@annotation(rule)")
    public Object check(ProceedingJoinPoint pjp, ReviewerOnly rule) throws Throwable {
        log.add("reviewerOnly:" + pjp.getSignature().getName());
        if (!"REVIEWER".equals(roles.getRole())) {
            throw new SecurityException(rule.value() + " は審査担当者だけが実行できます（role=" + roles.getRole() + "）");
        }
        return pjp.proceed();   // 11/14 の method.invoke(target, args) にあたる
    }
}
```

```java
@Configuration
@EnableAspectJAutoProxy
@ComponentScan("com.example.permit.review")
public class JdkConfig {
}
```

11/14 との違い：

- `InvocationTargetException` を外す処理が要りません。`pjp.proceed()` は、本物が投げた例外をそのまま投げます。APPLICANT で `approve` を呼ぶと `java.lang.SecurityException: 承認 は審査担当者だけが実行できます（role=APPLICANT）` が届き、REVIEWER なら `R-0001:APPROVED` が返りました [実測：verify/11-16/aop-proxy `AdviceTest#申請者は承認できない`、`#審査担当者なら承認できる`]。
- `@annotation(rule)` の `rule` は、アドバイスの引数名と一致させます。Spring は引数名を、`-parameters` で付く情報、デバッグ情報（ローカル変数表）の順に調べ、最後にポイントカット式から推測します [ソース：v5.3.20 AbstractAspectJAdvice.java L449-461](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-aop/src/main/java/org/springframework/aop/aspectj/AbstractAspectJAdvice.java#L449-L461)、[DefaultParameterNameDiscoverer.java L47-48](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-core/src/main/java/org/springframework/core/DefaultParameterNameDiscoverer.java#L47-L48)。リファレンスのこの節は、5.3.20 版ではデバッグ情報（`-g:vars` 以上）だけを挙げ、`-parameters` には触れていません [一次情報：Core 5.4.4 Determining Argument Names](https://docs.spring.io/spring-framework/docs/5.3.20/reference/html/core.html#aop-ataspectj-advice-params-names)。11/13 午前の資料3節（引数名での Bean の解決）と同じ仕組みです。

### 間違えやすい点

どちらも、**起動エラーにならずに、ただ動きません**。

- **`@EnableAspectJAutoProxy` を書き忘れる。** Aspect の Bean はあるのに、`ReviewService` の Bean は `ReviewServiceImpl` のまま（プロキシでない）で、APPLICANT でも承認できました [実測：verify/11-16/aop-proxy `ProxyKindTest#EnableAspectJAutoProxyがないとAspectがBeanでもプロキシにならない`]。

  ```text
  [no @EnableAspectJAutoProxy] reviewService: com.example.permit.review.ReviewServiceImpl (super=java.lang.Object, interfaces=[interface com.example.permit.review.ReviewService], jdk=false, cglib=false), aspect bean present: true
  ```

- **`@Aspect` だけで `@Component` を付け忘れる。** スキャン対象のパッケージにあっても Bean にならず、動きませんでした [実測：verify/11-16/aop-proxy `AdviceTest#ComponentのないAspectはスキャンしても動かない`]。

「アドバイスが動かない」ときは、まず注入された Bean のクラス名を見ます（4節）。プロキシのクラス名でなければ、この2つを疑います。

### 確認問題

**Q1-1.** `@Aspect` と `@Around` を書いたクラスを `@ComponentScan` の対象パッケージに置きました。アドバイスが動きません。考えられる原因を2つ挙げてください。

### 解答

**A1-1.** (1) クラスに `@Component` がなく Bean になっていない（[Core 5.4.2](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-at-aspectj)）。(2) 設定クラスに `@EnableAspectJAutoProxy` がない（[Core 5.4.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-aspectj-support)）。どちらも起動エラーにはなりません [実測：verify/11-16/aop-proxy]。ほかに、ポイントカットが対象のメソッドに合っていない場合もあります（3節）。

---

## 2. アドバイスの種類と実行順

### 何のための仕組みか

「前に割り込む」以外にも、「正常に終わった後」「例外の後」「どちらでも最後に」など、割り込むタイミングを選べます [一次情報：Core 5.4.4](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-advice)。

### 構文とルール

| アドバイス | 動くタイミング | 11/14 の `invoke` で書くと |
|---|---|---|
| `@Before` | 本物を呼ぶ前 | `method.invoke` の前 |
| `@AfterReturning` | 本物が正常に戻った後。`returning` で戻り値を受け取れる | `method.invoke` の後 |
| `@AfterThrowing` | 本物が例外を投げた後。`throwing` で例外を受け取れる | `catch` の中 |
| `@After` | 正常でも例外でも、最後に | `finally` の中 |
| `@Around` | 前後の両方。`proceed()` を呼ぶかどうかも決められる | `invoke` 全体 |

1つの Aspect の中で同じメソッドに5種類を掛けて、順番を記録しました。

```java
@Pointcut("execution(* com.example.permit.review.ReviewService.status(..))")
void status() {
}

@Around("status()")      public Object around(ProceedingJoinPoint pjp) throws Throwable { ... }
@Before("status()")      public void before() { ... }
@After("status()")       public void after() { ... }
@AfterReturning(pointcut = "status()", returning = "result") public void afterReturning(Object result) { ... }
@AfterThrowing(pointcut = "status()", throwing = "ex")       public void afterThrowing(Exception ex) { ... }
```

[実測：verify/11-16/aop-proxy `AdviceTest#正常終了したときのアドバイスの順番`、`#例外のときのアドバイスの順番`]

```text
status(R-0001) advice order: [around:前, before, afterReturning:R-0001:UNDER_REVIEW, after, around:後（正常）]
status(X-1) advice order: [around:前, before, afterThrowing:IllegalArgumentException, after, around:後（例外 IllegalArgumentException）]
```

この順番はリファレンスのとおりです。同じ Aspect の中では `@Around`、`@Before`、`@After`、`@AfterReturning`、`@AfterThrowing` の順に優先度が高く、ただし `@After` は「finally」の意味なので `@AfterReturning`・`@AfterThrowing` の後に動きます（Spring 5.2.7 以降） [一次情報：Core 5.4.4 Advice Ordering](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-ataspectj-advice-ordering)。

### 間違えやすい点

- **別の Aspect どうしの順番は、指定しないと決まりません。** `@Order` を付けるか `Ordered` を実装して、値の小さいほうが先（外側）になります [一次情報：Core 5.4.4 Advice Ordering](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-ataspectj-advice-ordering)（"unless you specify otherwise, the order of execution is undefined"）。この資料では2つの Aspect の順番は実測していません【未確認】。午後の `@Transactional` も、複数のアドバイスと並んだときの順番を `@EnableTransactionManagement` の `order` 属性で決めます（既定は `Ordered.LOWEST_PRECEDENCE`） [一次情報：EnableTransactionManagement#order](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html#order--)（"Indicate the ordering of the execution of the transaction advisor when multiple advices are applied at a specific joinpoint."）。
- **同じ Aspect に同じ種類のアドバイスを2つ書くと、順番は決まりません**（リフレクションではソースの宣言順が取れないため） [一次情報：同上](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-ataspectj-advice-ordering)。1種類につき1つにまとめます。
- **`@Around` で `proceed()` を呼び忘れると、本物が呼ばれません。** 本物を動かすには、アドバイスの中で `proceed()` を呼ぶ必要があります [一次情報：Core 5.4.4 Around Advice](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-ataspectj-around-advice)（"you must invoke proceed() on the ProceedingJoinPoint in order for the underlying method to run"）。演習の「前後にログ」を `@Around` で書くなら、`proceed()` の戻り値を `return` します。戻り値を返し忘れたときの挙動は実測していません【未確認】。

### 確認問題

**Q2-1.** 「メソッドの開始と終了をログに出す。例外で終わったときも、終了のログは必ず出す」を、`@Around` を使わずに書くとき、どのアドバイスの組み合わせにしますか。

**Q2-2.** `status("X-1")` が例外を投げたとき、`@AfterReturning` は動きますか。

### 解答

**A2-1.** `@Before`（開始）と `@After`（終了）です。`@After` は正常でも例外でも動きます（[Core 5.4.4](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-advice-after-finally)）。`@AfterReturning` だと、例外のときに終了のログが出ません。

**A2-2.** 動きません。実測では `afterThrowing` と `after` が動き、`afterReturning` は記録されていませんでした [実測：verify/11-16/aop-proxy `AdviceTest#例外のときのアドバイスの順番`]。

---

## 3. ポイントカット式

### 何のための仕組みか

「どのメソッドに割り込むか」を式で書きます。Spring AOP が対象にできるのは**メソッドの実行**だけです [一次情報：Core 5.4.3 Supported Pointcut Designators](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-pointcuts-designators)。

### 構文とルール

よく使う2つです [一次情報：Core 5.4.3](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-pointcuts-designators)。

| 指定子 | 意味 | 例 |
|---|---|---|
| `execution` | メソッドのシグネチャで選ぶ。Spring AOP で主に使うもの | `execution(* com.example.permit.review.ReviewService.status(..))` |
| `@annotation` | 実行されるメソッドに、指定したアノテーションが付いているかで選ぶ | `@annotation(com.example.permit.review.ReviewerOnly)`、引数で受け取るなら `@annotation(rule)` |

`execution` の書き方は `execution(戻り値の型 パッケージ.型.メソッド名(引数))` です。`*` は任意の1つ、`..` は引数なら任意の個数、パッケージなら任意の階層を表します。

### 間違えやすい点

**(1) `@annotation` は、インターフェースのメソッドに付けた注釈を見ません。** `reject` の `@ReviewerOnly` は `ReviewService`（インターフェース）にだけ付けています。APPLICANT で呼ぶと、JDK プロキシでも CGLIB でも**アドバイスが動かず、却下できてしまいました** [実測：verify/11-16/aop-proxy `AdviceTest#インターフェースのメソッドにだけ付けた注釈にannotation指定子はマッチしない`]。

```text
[JdkConfig] reject as APPLICANT: R-0001:REJECTED, advice=[]
[CglibConfig] reject as APPLICANT: R-0001:REJECTED, advice=[]
```

Spring は、ポイントカットを照合するとき、呼ばれたメソッドを**対象クラスのメソッド**（実装クラスの `reject`）に置き換えてから照合しています [ソース：v5.3.20 AspectJExpressionPointcut.java L428-429](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-aop/src/main/java/org/springframework/aop/aspectj/AspectJExpressionPointcut.java#L428-L429)（`AopUtils.getMostSpecificMethod(method, targetClass)`）。11/14 の2節のとおり、実装クラスのメソッドからは、インターフェースのメソッドの注釈は見えません。

**11/14 の自作プロキシとは逆**です。11/14 では、`invoke` に渡る `Method` がインターフェースのものだったので、実装クラスにだけ付けた注釈が見えませんでした。「どちらの `Method` を見ているか」で結果が変わるので、`@annotation` で選ぶアノテーションは**実装クラスのメソッドに付けます**。

**(2) 書き間違えたときの結果は、書き間違え方で変わります。** 予想と違った点があったので、3通りを実測しました [実測：verify/11-16/aop-proxy `PointcutTest`]。

| 書き間違え | 結果 |
|---|---|
| 型名（`…review.ReviewServce.*(..)`） | **起動エラー**：`IllegalArgumentException: warning no match for this type name: com.example.permit.review.ReviewServce [Xlint:invalidAbsoluteTypeName]` |
| ワイルドカードを含むパッケージ名（`com.example.permit.reveiw..*.*(..)`） | **起動は成功し、何も起きない** |
| 括弧の閉じ忘れ | 起動エラー：`IllegalArgumentException: Pointcut is not well-formed: expecting ')' at character position 0` |

ワイルドカードを含む式は、何にも合わなくてもエラーになりません。新しいポイントカットを書いたら、アドバイスが実際に動くことをテストで確かめます。

**(3) Spring AOP が対応していない指定子は、起動エラーになります。** `call`、`get`、`set`、`withincode`、`cflow` などは使えません [一次情報：Core 5.4.3 Other pointcut types](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-pointcuts-designators)。

リファレンスには「`IllegalArgumentException` が投げられる」とありますが、`call(...)` で試すと、出たのは AspectJ の `UnsupportedPointcutPrimitiveException` でした [実測：verify/11-16/aop-proxy `PointcutTest#対応していない指定子callは起動エラー`]。`javap` で確かめると、このクラスは `IllegalArgumentException` ではなく `java.lang.RuntimeException` を直接継承しています（`public class org.aspectj.weaver.tools.UnsupportedPointcutPrimitiveException extends java.lang.RuntimeException`、aspectjweaver 1.9.7） [実測：verify/11-16/aop-proxy `log/javap-UnsupportedPointcutPrimitiveException.log`]。**リファレンスの記述と実際の例外の型が一致しない**ので、`catch (IllegalArgumentException e)` で捕まえる前提のコードは書かないでください。

```text
Caused by: org.aspectj.weaver.tools.UnsupportedPointcutPrimitiveException: Pointcut expression 'call(* com.example.permit.review.ReviewService.*(..))' contains unsupported pointcut primitive 'call'
```

### 確認問題

**Q3-1.** 演習で、`@Audit` をインターフェースのメソッドに付け、`@Around("@annotation(com.example.permit.audit.Audit)")` と書きました（パッケージ名は例）。ログが出ません。原因は何で、どう直しますか。

**Q3-2.** ポイントカットを `execution(* com.example.permit.servise..*.*(..))` と書き間違えました。起動時に気づけますか。

### 解答

**A3-1.** `@annotation` は実装クラスのメソッドに対して照合されるので、インターフェースのメソッドの注釈は見えません（[AspectJExpressionPointcut.java L428-429](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-aop/src/main/java/org/springframework/aop/aspectj/AspectJExpressionPointcut.java#L428-L429)）。`@Audit` を実装クラスのメソッドに付けます [実測：verify/11-16/aop-proxy `AdviceTest#インターフェースのメソッドにだけ付けた注釈にannotation指定子はマッチしない`]。

**A3-2.** 気づけません。ワイルドカード（`..`）を含むパッケージ名の書き間違いでは、起動は成功し、アドバイスが動かないだけでした [実測：verify/11-16/aop-proxy `PointcutTest#ワイルドカードを含むパッケージ名の書き間違いは起動も成功し何も起きない`]。テストでアドバイスが動くことを確かめます。

---

## 4. プロキシの種類と `proxyTargetClass`

### 何のための仕組みか

Spring AOP は、JDK プロキシ（11/14 の `java.lang.reflect.Proxy`）か CGLIB（クラスを継承したサブクラスを実行時に作る）のどちらかでプロキシを作ります [一次情報：Core 5.8](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-proxying)。どちらになるかで、「注入できる型」と「アドバイスが掛かるメソッド」が変わります。

### 構文とルール

| `proxyTargetClass` | 対象の Bean | 作られるプロキシ |
|---|---|---|
| `false`（既定） | インターフェースを1つ以上実装している | JDK プロキシ。実装しているインターフェースすべてを実装する |
| `false`（既定） | インターフェースを実装していない | CGLIB |
| `true` | どちらでも | CGLIB |

[一次情報：Core 5.8](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-proxying)（"If the target object to be proxied implements at least one interface, a JDK dynamic proxy is used. ... If the target object does not implement any interfaces, a CGLIB proxy is created."）、[一次情報：EnableAspectJAutoProxy#proxyTargetClass](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/context/annotation/EnableAspectJAutoProxy.html#proxyTargetClass--)（"The default is false."）

ソースでは、`proxyTargetClass` が `false` のとき、Bean のクラスのインターフェースを調べます。`InitializingBean` などのコールバック用のインターフェースや、メソッドのないインターフェースしかなければ、CGLIB にします [ソース：v5.3.20 ProxyProcessorSupport.java L104-123](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-aop/src/main/java/org/springframework/aop/framework/ProxyProcessorSupport.java#L104-L123)。

実際に注入された Bean のクラスです（`$Proxy` の番号と `$$` の後ろの値は実行ごとに変わります） [実測：verify/11-16/aop-proxy `ProxyKindTest`]。

| 設定 | Bean | クラス名 | 親クラス |
|---|---|---|---|
| `proxyTargetClass = false` | `ReviewService`（インターフェースあり） | `jdk.proxy2.$Proxy29` | `java.lang.reflect.Proxy` |
| `proxyTargetClass = false` | `NoticeWriter`（インターフェースなし） | `com.example.permit.review.NoticeWriter$$EnhancerBySpringCGLIB$$e6ba1122` | `NoticeWriter` |
| `proxyTargetClass = true` | `ReviewService` | `com.example.permit.review.ReviewServiceImpl$$EnhancerBySpringCGLIB$$acbda0e5` | `ReviewServiceImpl` |
| どちらでも | `RoleHolder`（アドバイスが掛からない） | `com.example.permit.review.RoleHolder` | `Object` |

見分け方：

- `$Proxy` で始まり、親クラスが `java.lang.reflect.Proxy` → JDK プロキシ
- `$$EnhancerBySpringCGLIB$$` を含み、親クラスが本物のクラス → CGLIB
- 本物のクラス名のまま → プロキシになっていない（アドバイスが1つも掛からない Bean）

コードでは `bean.getClass().getName()` のほか、`AopUtils.isJdkDynamicProxy(bean)`・`AopUtils.isCglibProxy(bean)` で調べられます（上の表はこの3つで出力しました）。Eclipse のデバッガでの表示は、この資料では確認していません【未確認】。演習では、デバッガの式の評価で `getClass().getName()` を見て、上の表と比べてください。

### 間違えやすい点

**(1) JDK プロキシのとき、実装クラスの型では注入できません。** 11/14 の4節のキャストと同じ理由です。`ReviewServiceImpl` 型のコンストラクタ引数で受け取ろうとすると、起動エラーになりました [実測：verify/11-16/aop-proxy `ProxyKindTest#JDKプロキシのとき実装クラスの型では注入できない`]。

```text
org.springframework.beans.factory.UnsatisfiedDependencyException: Error creating bean with name 'com.example.permit.verify.Configs$ImplConsumer': Unsatisfied dependency expressed through constructor parameter 0; nested exception is org.springframework.beans.factory.BeanNotOfRequiredTypeException: Bean named 'reviewServiceImpl' is expected to be of type 'com.example.permit.review.ReviewServiceImpl' but was actually of type 'jdk.proxy2.$Proxy29'
```

`but was actually of type 'jdk.proxy2.$Proxy…'` が出たら、インターフェースの型で受け取るように直します。`proxyTargetClass = true` にすれば注入はできます [実測：verify/11-16/aop-proxy `ProxyKindTest#CGLIBなら実装クラスの型でも注入できる`]。ただしそれは、0節の Boot の既定に合わせることになり、現場の設定とずれます。

**(2) JDK プロキシで割り込めるのは、インターフェースの public メソッドだけです。** CGLIB なら protected のメソッドや、必要ならパッケージプライベートのメソッドも割り込めます [一次情報：Core 5.4.3](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-pointcuts-designators)（"For JDK proxies, only public interface method calls on the proxy can be intercepted. With CGLIB, public and protected method calls on the proxy are intercepted"）。

**(3) CGLIB では `final` のメソッドに割り込めません。** サブクラスで上書きできないためです [一次情報：Core 5.8](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-proxying)（"With CGLIB, final methods cannot be advised"）。`NoticeWriter` の `final` の `rewrite` に `@ReviewerOnly` を付けても、APPLICANT で呼べてしまい、エラーも出ませんでした [実測：verify/11-16/aop-proxy `AdviceTest#finalメソッドにはCGLIBでもアドバイスが掛からない`]。同じクラスの `final` でない `write` には掛かりました [実測：同 `#インターフェースのないBeanにもCGLIBでアドバイスが掛かる`]。

### 確認問題

**Q4-1.** 既定の設定（`proxyTargetClass` を書かない）で、`ApplicationService` インターフェースを実装した `ApplicationServiceImpl` にアドバイスを掛けました。デバッガで見える注入された Bean のクラス名は、どちらの形になりますか。`ApplicationService` を実装しない場合はどうですか。

**Q4-2.** 起動時に `BeanNotOfRequiredTypeException: ... but was actually of type 'jdk.proxy2.$Proxy31'` が出ました。何が起きていて、どう直しますか。

### 解答

**A4-1.** インターフェースがあれば JDK プロキシなので `jdk.proxy2.$Proxy数字` の形、なければ CGLIB なので `ApplicationServiceImpl$$EnhancerBySpringCGLIB$$…` の形です（[Core 5.8](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-proxying)） [実測：verify/11-16/aop-proxy `ProxyKindTest#既定ではインターフェースがあればJDKプロキシ_なければCGLIB`]。パッケージ名 `jdk.proxy2` と番号は実測値で、仕様では決まっていません（11/14 の3節）。

**A4-2.** Bean は JDK プロキシなのに、実装クラスの型で注入しようとしています。JDK プロキシはインターフェースを実装するだけで、実装クラスのサブクラスではありません。注入先の型をインターフェースに直します [実測：verify/11-16/aop-proxy `ProxyKindTest#JDKプロキシのとき実装クラスの型では注入できない`]。

---

## 5. 自己呼び出しでアドバイスが動かない理由

### 何のための仕組みか

ここは「仕組み」ではなく「仕組みの限界」です。Spring AOP はプロキシで割り込むので、**プロキシを通った呼び出しにしか割り込めません**。11/14 の3節の (3) と同じ構造です。

### 構文とルール

リファレンスの説明は次のとおりです [一次情報：Core 5.8.1 Understanding AOP Proxies](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-understanding-aop-proxies)。

- 呼び出し側が持っているのはプロキシなので、プロキシへの呼び出しにはアドバイスが動く。
- 呼び出しが本物に届いた後、本物が自分のメソッドを `this.bar()` のように呼ぶと、それはプロキシではなく `this` への呼び出しになる。
- そのため、自己呼び出しではアドバイスが動かない（"self-invocation is not going to result in the advice associated with a method invocation getting a chance to run"）。

```text
呼び出し側 ──approveAll()──▶ プロキシ ──▶ ReviewerOnlyAspect（approveAll には @ReviewerOnly がないので素通り）
                                              │
                                              ▼
                                       ReviewServiceImpl#approveAll
                                              │ this.approve(no)   ← this は本物。プロキシを通らない
                                              ▼
                                       ReviewServiceImpl#approve（@ReviewerOnly 付きだが、アドバイスは動かない）
```

実測では、JDK プロキシでも CGLIB でも、APPLICANT で `approveAll` 経由なら承認できてしまい、アドバイスの記録は空でした [実測：verify/11-16/aop-proxy `AdviceTest#自己呼び出しではアドバイスが動かない`]。

```text
[JdkConfig] approveAll as APPLICANT: [R-0001:APPROVED, R-0002:APPROVED], advice=[]
[CglibConfig] approveAll as APPLICANT: [R-0001:APPROVED, R-0002:APPROVED], advice=[]
```

CGLIB はサブクラスなので「`this` もプロキシになるのでは」と考えがちですが、Spring の CGLIB プロキシは、アドバイスの後で本物のインスタンス（`target`）を呼びます [ソース：v5.3.20 CglibAopProxy.java L692-708](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-aop/src/main/java/org/springframework/aop/framework/CglibAopProxy.java#L692-L708)（`target = targetSource.getTarget()`、`new CglibMethodInvocation(proxy, target, ...).proceed()`）。本物の中の `this` は本物を指すので、結果は JDK プロキシと同じでした。

### 間違えやすい点

**対処の第一は、自己呼び出しをしない形に直すことです。** リファレンスは、`AopContext.currentProxy()` でプロキシを取り出して呼ぶ方法も示していますが、コードが Spring AOP に強く結び付くので勧めていません [一次情報：Core 5.8.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-understanding-aop-proxies)（"The best approach ... is to refactor your code such that the self-invocation does not happen."）。`AopContext` を使う方法は実測していません【未確認】。

自己呼び出しをなくすには、たとえば次のようにします。

- 割り込みたいメソッドを別の Bean に移し、その Bean を注入して呼ぶ。
- 呼び出し側（Controller など）から、割り込みたいメソッドを直接呼ぶ。

午後の `@Transactional` でも同じことが起き、そちらは「ロールバックされない」という形で表に出ます。

### 確認問題

**Q5-1.** 演習で、`@Audit` 付きの `submit()` を、同じクラスの `submitAll()` の中から `this.submit()` で呼びました。`submitAll()` を呼んだとき、`submit()` の前後のログは出ますか。理由も答えてください。

### 解答

**A5-1.** 出ません。`this.submit()` はプロキシではなく本物への呼び出しなので、アドバイスが動きません（[Core 5.8.1](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html#aop-understanding-aop-proxies)）。`proxyTargetClass` を `true` にしても同じです [実測：verify/11-16/aop-proxy `AdviceTest#自己呼び出しではアドバイスが動かない`]。

---

## 実測した環境

| 項目 | バージョン |
|---|---|
| JDK | Temurin 17.0.20.1 |
| Maven | 3.10.0（maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1） |
| Spring Framework | 5.3.20（`spring-framework-bom`） |
| AspectJ | `aspectjweaver` 1.9.7 |
| JUnit | 5.10.2（`junit-bom`） |
| OS | Windows 11 |
| 実測日 | 2026-11-24 |

実行のしかたとログは、`verify/11-16/aop-proxy/README.md` にあります。

## 【未確認】の一覧

| 事項 | 理由 | 確かめ方 |
|---|---|---|
| 書籍が Boot を使っているか、本文の記述 | 書籍の本文を確認していない | 書籍の該当章を読む（11/13 から継続） |
| 現場で使っている `aspectjweaver` の版 | 現場の情報がない | 現場の `pom.xml` を見る |
| 2つの Aspect の実行順を `@Order` で決めたときの結果 | 実測していない | `@Order` を付けた Aspect を2つ用意し、`AdviceLog` で順番を見る |
| `@Around` で `proceed()` の戻り値を返し忘れたときの挙動 | 実測していない | 戻り値を返さない `@Around` を書き、呼び出し側が受け取る値を見る |
| Eclipse のデバッガで、注入された Bean のクラス名がどう表示されるか | 実測していない（演習で行う） | 演習で、変数ビューと式の評価の両方で確かめる |
| `AopContext.currentProxy()` で自己呼び出しにアドバイスが掛かること | 実測していない。勧めない方法のため | `@EnableAspectJAutoProxy(exposeProxy = true)` にして試す |

## 参照した一次情報

- Spring Framework 5.3 リファレンス Core Technologies（5.3、5.4.1、5.4.2、5.4.3、5.4.4、5.8、5.8.1）
  - https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/core.html
- Spring Framework 5.3 Javadoc：[EnableAspectJAutoProxy](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/context/annotation/EnableAspectJAutoProxy.html)、[EnableTransactionManagement](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html)
- Spring Framework 5.3.20 ソース（GitHub `v5.3.20` タグ）：`build.gradle`、`AspectJExpressionPointcut`、`ProxyProcessorSupport`、`CglibAopProxy`、`AbstractAspectJAdvice`、`DefaultParameterNameDiscoverer`
  - https://github.com/spring-projects/spring-framework/tree/v5.3.20
- Spring Boot 3.2.0 ソース（書籍との違いの節のみ）：`AopAutoConfiguration`
  - https://github.com/spring-projects/spring-boot/tree/v3.2.0
