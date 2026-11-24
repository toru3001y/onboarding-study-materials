# verify/11-13/di-resolution

`11-13_午前_座学資料_DI.md` の1〜3節（コンストラクタインジェクション、型による解決とエラー、`@Qualifier`・`@Primary`）の記述を確かめるプロジェクト。

## 確かめたこと

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `ResolutionTest#コンストラクタが1つならAutowiredなしで注入される` | コンストラクタが1つだけなら `@Autowired` なしで注入される | 注入された |
| `ResolutionTest#候補が0個なら…` | 候補が0個のときの例外 | `UnsatisfiedDependencyException` ← `NoSuchBeanDefinitionException` |
| `ResolutionTest#候補が2個なら…` | 候補が2個のときの例外 | `UnsatisfiedDependencyException` ← `NoUniqueBeanDefinitionException` |
| `ResolutionTest#Primaryが付いたBeanが選ばれる` | `@Primary` で解消できる | mail が選ばれた |
| `ResolutionTest#QualifierはPrimaryより優先される` | `@Primary`（mail）と `@Qualifier("postal")` が両方あるとき | postal が選ばれた |
| `ResolutionTest#Qualifierの値に一致する候補がなければ…` | `@Qualifier("postal")` に一致する修飾子も Bean 名もないとき | `NoSuchBeanDefinitionException`（`Dependency annotations` に `@Qualifier("postal")` が出る） |
| `ResolutionTest#Primaryが2つなら…` | `@Primary` を2つに付けたとき | `NoUniqueBeanDefinitionException: ... more than one 'primary' bean found among candidates` |
| `NameFallbackTest` | 修飾子なしで、引数名と Bean 名が一致する候補が選ばれるか | 通常のビルドでは選ばれた。デバッグ情報なし（`-Dmaven.compiler.debug=false`）では引数名が取れず `NoUniqueBeanDefinitionException` |

## 実行コマンド

```bash
# 作業シェルだけで JDK 17 を使う
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                                                       # → log/mvn-test.log
mvn -B clean test -Dmaven.compiler.debug=false -Dtest=NameFallbackTest   # → log/mvn-test-debug-false.log
```

2つ目のコマンドのあとは、`mvn clean test` で通常のビルドに戻す（`target/classes` がデバッグ情報なしのまま残るため）。

## ログの見どころ

- `log/mvn-test.log`：`===== none =====` などで囲んだ部分が、各例外の `toString()` と `Caused by:` の連鎖。その直前の `警告: Exception encountered during context initialization - cancelling refresh attempt: ...` は、Spring（`AbstractApplicationContext#refresh`）が出すログ
- `log/mvn-test-debug-false.log`：`parameter names seen by Spring: null` と、`===== no-param-names =====` の部分

## 依存関係と根拠

| 依存 | バージョン | 根拠 |
| --- | --- | --- |
| `spring-context` | 5.3.20（`spring-framework-bom`） | 指示書 3.2 |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 指示書 3.2 |
| maven-compiler-plugin / maven-surefire-plugin | 3.16.0 / 3.6.1 | permit-app と同じ（11/13 に Surefire 3.6.1 の動作要件を確認済み） |

ログ実装は入れていない。Spring 5.3 の `spring-jcl` は Log4j 2・SLF4J がないとき `java.util.logging` を使う（[ソース：v5.3.20 LogAdapter.java](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-jcl/src/main/java/org/apache/commons/logging/LogAdapter.java)）。

## 実行環境

- JDK：Temurin 17.0.20.1（`C:\pleiades\2026-09\java\17`）
- Maven：3.10.0
- OS：Windows 11（platform encoding MS932）
- 実行日：2026-11-24
