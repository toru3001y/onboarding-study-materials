# verify/11-13/property-profile

`11-13_午前_座学資料_DI.md` の4節（`@PropertySource`・`Environment`・`@Value`）と5節（`@Profile`）の記述を確かめるプロジェクト。

## 確かめたこと

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `PropertySourceTest#Environmentから値を読む` | `getProperty`、型変換、既定値、`getRequiredProperty` | キーがないと `getProperty` は `null`、`getRequiredProperty` は `IllegalStateException: Required key 'notice.missing' not found` |
| `PropertySourceTest#encodingを指定しないと…` | UTF-8 で書いた `申請管理係` を、`encoding` なしで読む | 15文字（`\u00E7\u0094\u00B3...`）。1バイトが1文字として読まれた |
| `PropertySourceTest#encodingにUTF8を指定すると…` | `encoding = "UTF-8"` を付けて読む | 5文字（`\u7533\u8ACB\u7BA1\u7406\u4FC2`）で正しく読めた |
| `PropertySourceTest#ファイルがないと起動に失敗する` | 存在しないファイルを指定する | `BeanDefinitionStoreException` ← `FileNotFoundException` |
| `PropertySourceTest#ignoreResourceNotFoundなら…` | `ignoreResourceNotFound = true` | 起動した（INFO ログ `Properties location [...] not resolvable` が出る） |
| `PropertySourceTest#システムプロパティは…優先される` | 同じキーをシステムプロパティにも置く | システムプロパティの値が返った。検索順は `[systemProperties, systemEnvironment, class path resource [notice.properties]]` |
| `ValueTest#PSPCがないと…` | `PropertySourcesPlaceholderConfigurer` なしで、存在しないキーを `@Value` で受ける | 起動し、`${notice.missing}` という文字列がそのまま入った |
| `ValueTest#PSPCがあると…` | `static` の `PropertySourcesPlaceholderConfigurer` を定義する | `BeanCreationException` ← `IllegalArgumentException: Could not resolve placeholder 'notice.missing' in value "${notice.missing}"` |
| `ProfileTest`（7件） | プロファイルの指定方法：なし、`setActiveProfiles`、システムプロパティ、`ServletContext` の init-param、環境変数、`default` プロファイル | 下の「環境変数での実行」を参照。何も指定しないと `NoSuchBeanDefinitionException` |
| `ActiveProfilesTest` | テストでの `@ActiveProfiles` | postal が注入された |
| `ProfileInPropertiesFileTest` | `@PropertySource` のファイルに `spring.profiles.active=postal` を書く | この構成では `active profiles=[postal]` になった（どの構成でも効くかは未確認。資料の5節を参照） |

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                                               # → log/mvn-test.log（17件、うち1件スキップ）
SPRING_PROFILES_ACTIVE=postal mvn -B test -Dtest=ProfileTest   # → log/mvn-test-env-postal.log
```

### 環境変数での実行

- 環境変数 `SPRING_PROFILES_ACTIVE` がないときは、`環境変数SPRING_PROFILES_ACTIVEで指定する` をスキップする（1件スキップ）。
- 環境変数を設定したときは、このテストが動き、`SPRING_PROFILES_ACTIVE=postal -> active profiles [postal], channel=postal` と出る。
- 「何も指定しない」系の2件は、環境変数があると前提が崩れるのでスキップする（2件スキップ）。

## 依存関係と根拠

| 依存 | バージョン | 根拠 |
| --- | --- | --- |
| `spring-context`、`spring-web`、`spring-test` | 5.3.20（`spring-framework-bom`） | 指示書 3.2。`spring-web` は `AnnotationConfigWebApplicationContext`、`spring-test` は `MockServletContext` と `@ActiveProfiles` のため |
| `javax.servlet-api` | 4.0.1（`provided`） | 指示書 3.2。`MockServletContext` が使う |
| `junit-jupiter` | 5.10.2（`junit-bom`） | 指示書 3.2 |

## 実行環境

- JDK：Temurin 17.0.20.1、Maven 3.10.0、Windows 11（platform encoding MS932）
- 実行日：2026-11-24
