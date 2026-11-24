# verify/11-17/validator-jakarta-mistake

`11-17_午後_座学資料_JSONと入力チェック.md` の4節で使う比較用プロジェクトです。

- 誤り方：`mvc-api` から **Hibernate Validator だけを 7.0.7.Final に上げた** 構成です。コードは javax.validation の注釈のままにしています。
- 確かめること：この誤りでどう振る舞うかを確かめます。
- このプロジェクトの扱い：誤った構成を再現するためのものです。実装の手本にはしないでください。
- Controller など：`mvc-api` と同じクラスをコピーしました（`ReviewScheduleForm`、`ReviewScheduleController` ほか）。
- 構成：WAR にはせず、MockMvc だけで確かめています。

## 2つの構成

| 構成 | 依存関係 | 結果 |
| --- | --- | --- |
| 既定（プロファイル `keep-javax-api` が `activeByDefault`） | `hibernate-validator` 7.0.7.Final ＋ `javax.validation:validation-api` 2.0.1.Final を明示 | コンパイルも起動も成功します。**入力チェックは黙って行われません**（下表） |
| `-P bump-only` | `hibernate-validator` 7.0.7.Final だけ（javax.validation の API がない） | **コンパイルエラー**：`package javax.validation.constraints does not exist`、`package javax.validation does not exist`、`cannot find symbol`（`log/mvn-test-bump-only.log`） |

`-P bump-only` を指定すると、`activeByDefault` のプロファイルは無効になります。`mvn help:active-profiles -P bump-only` の結果は `bump-only` だけでした（`log/active-profiles.log`）。

## 確かめたこと（既定の構成、`log/mvn-test.log`）

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `MistakeTest#クラスパスにある検証API` | API と実装の有無 | `javax.validation.Validator`、`jakarta.validation.Validator`、`org.hibernate.validator.HibernateValidator` のどれもクラスパスにありました |
| `MistakeTest#javaxのAPIからは実装が見つからない` | `javax.validation.Validation.buildDefaultValidatorFactory()` | `javax.validation.NoProviderFoundException: Unable to create a Configuration, because no Bean Validation provider could be found. …` |
| 同上 | `jakarta.validation.Validation.buildDefaultValidatorFactory()` | HV 7.0.7 は見つかりましたが、EL の初期化で失敗しました。<br>`jakarta.validation.ValidationException: HV000183: Unable to initialize 'jakarta.el.ExpressionFactory'. …`<br>`org.glassfish:jakarta.el` 3.0.4 のパッケージは `javax.el` で、`jakarta.el.ExpressionFactory` はクラスパスにありません |
| `MistakeTest#起動は成功し_入力エラーのJSONがそのまま登録される` | `mvc-api` で 400 になった JSON を `@Valid` 付きのメソッドへ送る | `mvcValidator` は `OptionalValidatorFactoryBean` でした。結果は **201 で登録されました**（`"receiptNo":"X-1"`、解決された例外なし） |
| （ログ） | Spring が出した記録 | `OptionalValidatorFactoryBean` のログが debug（JUL の FINE。日本語環境では「普通」と表示される）で1行だけ出ました。<br>`Failed to set up a Bean Validation provider`<br>このログを見るには、テストで JUL の設定を変える必要がありました（`MistakeTest#enableDebugLog`）。既定の設定では何も出ません |

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                                  # → log/mvn-test.log（3件）
MAVEN_OPTS='-Duser.language=en -Duser.country=US' \
  mvn -B test -P bump-only                   # → log/mvn-test-bump-only.log（BUILD FAILURE になるのが正しい結果）
```

`bump-only` は、コンパイルエラーのメッセージを英語で残すため、Maven の JVM のロケールを英語にして実行しました。

## 依存関係と環境

| 項目 | 値 | 版の根拠 |
| --- | --- | --- |
| `spring-webmvc`、`spring-test` | 5.3.20 | 現場と同じ |
| `jackson-databind`、`jackson-datatype-jsr310` | 2.12.6 | `mvc-api` と同じ |
| `hibernate-validator` | **7.0.7.Final**（誤り） | 7.0 系の最新版（[Hibernate Validator 7.0 series](https://hibernate.org/validator/releases/7.0/) の Maven artifacts）。7.0 は Jakarta Bean Validation 3.0（`jakarta.*` パッケージ）の実装 |
| `javax.validation:validation-api` | 2.0.1.Final（既定の構成だけ） | Spring 5.3.20 自身のビルドで使っている版（[build.gradle L272](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L272)） |
| `org.glassfish:jakarta.el` | 3.0.4（`provided`） | `mvc-api` と同じ |
| `junit-jupiter` | 5.10.2 | 現場と同じ |
| JDK / Maven | Temurin 17.0.20.1 / 3.10.0 | |
