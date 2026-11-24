# verify/11-16/aop-proxy

`11-16_午前_座学資料_SpringAOP.md` の記述を確かめるプロジェクト。Boot は使わず、`AnnotationConfigApplicationContext` と `@EnableAspectJAutoProxy` で確かめる。DB は使わない。

題材は 11/14 と同じ `@ReviewerOnly`（審査担当者だけが呼べるメソッド）。11/14 では `java.lang.reflect.Proxy` で書いた権限の確認を、`@Aspect`（`ReviewerOnlyAspect`）で書き直している。

## 構成

| パッケージ | クラス | 役割 |
| --- | --- | --- |
| `com.example.permit.review` | `ReviewService` / `ReviewServiceImpl` | インターフェースのある Service。`approve` は実装クラスに、`reject` はインターフェースに `@ReviewerOnly` を付けた |
| | `NoticeWriter` | インターフェースのない Bean。`rewrite` は `final` |
| | `RoleHolder`、`AdviceLog` | 役割の保持と、アドバイスが呼ばれた記録（実測用） |
| `…review.aspect` | `ReviewerOnlyAspect` | `@Around("@annotation(rule)")` で役割を確かめる |
| | `TraceAspect` | `status(..)` に5種類のアドバイスを掛け、順番を記録する |
| `…review.unregistered` | `UnregisteredAspect` | `@Aspect` だけで `@Component` がない（比較用） |
| `com.example.permit.verify`（test） | `Configs` | 実測用の設定クラス。スキャンに拾われないよう別パッケージに置いた |

## 確かめたこと

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `ProxyKindTest#既定では…` | 既定（`proxyTargetClass = false`）で注入される Bean のクラス | `ReviewService` は `jdk.proxy2.$Proxy29`（JDK プロキシ）、`NoticeWriter` は `NoticeWriter$$EnhancerBySpringCGLIB$$e6ba1122`（CGLIB）。番号とハッシュは実行ごとに変わる |
| `ProxyKindTest#proxyTargetClassをtrueに…` | `proxyTargetClass = true` | `ReviewServiceImpl$$EnhancerBySpringCGLIB$$…`。親クラスは `ReviewServiceImpl` |
| `ProxyKindTest#アドバイスの掛からないBeanは…` | ポイントカットに合わない Bean | プロキシにならない（`RoleHolder` のまま） |
| `ProxyKindTest#JDKプロキシのとき実装クラスの型では…` | `ReviewServiceImpl` 型のコンストラクタ引数で受け取る | `BeanNotOfRequiredTypeException: Bean named 'reviewServiceImpl' is expected to be of type 'com.example.permit.review.ReviewServiceImpl' but was actually of type 'jdk.proxy2.$Proxy29'` |
| `ProxyKindTest#CGLIBなら…` | 同じことを `proxyTargetClass = true` で | 注入できた |
| `ProxyKindTest#EnableAspectJAutoProxyがないと…` | `@EnableAspectJAutoProxy` を書き忘れる | Aspect の Bean はあるが、プロキシにならず、APPLICANT でも承認できた |
| `AdviceTest#審査担当者なら…`、`#申請者は…` | `approve` を役割ごとに呼ぶ | REVIEWER は通り、APPLICANT は `SecurityException` |
| `AdviceTest#インターフェースのメソッドにだけ付けた注釈に…` | インターフェースにだけ `@ReviewerOnly` がある `reject` | JDK・CGLIB のどちらでも**アドバイスが動かず素通りした**（11/14 の自作プロキシとは逆） |
| `AdviceTest#自己呼び出しでは…` | `approveAll` の中の `this.approve(...)` | JDK・CGLIB のどちらでもアドバイスは動かず、APPLICANT でも承認できた |
| `AdviceTest#インターフェースのないBeanにも…` | `NoticeWriter#write` | CGLIB でアドバイスが掛かり、`SecurityException` |
| `AdviceTest#finalメソッドには…` | `final` の `NoticeWriter#rewrite` | アドバイスが動かず素通りした |
| `AdviceTest#正常終了したとき…`、`#例外のとき…` | 5種類のアドバイスの順番 | 正常：`around:前 → before → afterReturning → after → around:後`。例外：`around:前 → before → afterThrowing → after → around:後（例外）` |
| `AdviceTest#ComponentのないAspectは…` | `@Component` のない `@Aspect` をスキャンする | Bean にならず、動かない |
| `PointcutTest#型名を書き間違えると…` | `execution(* …ReviewServce.*(..))` | **起動エラー**：`IllegalArgumentException: warning no match for this type name: com.example.permit.review.ReviewServce [Xlint:invalidAbsoluteTypeName]` |
| `PointcutTest#ワイルドカードを含む…` | `execution(* com.example.permit.reveiw..*.*(..))` | 起動は成功し、何も起きない |
| `PointcutTest#対応していない指定子callは…` | `call(...)` | 起動エラー：`UnsupportedPointcutPrimitiveException: … contains unsupported pointcut primitive 'call'` |
| `PointcutTest#括弧の閉じ忘れは…` | `)` の閉じ忘れ | 起動エラー：`IllegalArgumentException: Pointcut is not well-formed: expecting ')' at character position 0` |
| （`javap`） | `UnsupportedPointcutPrimitiveException` の親クラス | `java.lang.RuntimeException`。リファレンス（Core 5.4.3）の「`IllegalArgumentException` が投げられる」とは一致しない（`log/javap-UnsupportedPointcutPrimitiveException.log`） |

例外の全文は `log/mvn-test.log` の `===== … =====` で囲んだ部分にある。

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test        # → log/mvn-test.log（19件）

# AspectJ の例外の親クラス（jar は ~/.m2/repository/org/aspectj/aspectjweaver/1.9.7/ にある）
javap -cp aspectjweaver-1.9.7.jar org.aspectj.weaver.tools.UnsupportedPointcutPrimitiveException   # → log/javap-UnsupportedPointcutPrimitiveException.log
```

## 依存関係と環境

| 項目 | 値 | 版の根拠 |
| --- | --- | --- |
| `spring-context` | 5.3.20（`spring-framework-bom`） | 現場と同じ |
| `aspectjweaver` | 1.9.7 | Spring 5.3.20 自身のビルドで使っている版（[build.gradle L54-57](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L54-L57)）。JDK 17 で動くことは、このプロジェクトの19件で確かめた |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 現場と同じ |
| プラグイン | maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1 | 11/13 の verify と同じ |
| JDK / Maven | Temurin 17.0.20.1 / 3.10.0 | |
| 実行日 | 2026-11-24 | |
