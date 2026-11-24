# verify/11-23/test-review

11/23 の座学資料（[11-23_座学資料_AI生成テストのレビュー観点.md](../../../materials/11-23_座学資料_AI生成テストのレビュー観点.md)）で使った実測です。スケジュールの5つのレビュー観点それぞれについて、次の2つを並べて置いています。

- **ダメなテスト（`Bad…Test`）**：AI が生成しがちな形
- **直したテスト（`Good…Test`）**：同じ仕様を確かめ直したもの

本体にバグを3種類わざと仕込み、ダメなテストがバグを**見逃す**（通る）こと、直したテストが**検出する**（落ちる）ことを確かめました。

題材は、11/19 の `ReviewSchedulePlanner`（審査予定）に状態遷移（予約済み → 確定 → 完了、取消は完了前だけ）と保存先を足したものです。

## 仕組み

本体の実装は、Maven のプロファイルで差し替えます。テストのコードは、どのプロファイルでも同じです。

| プロファイル | 本体の実装のフォルダ | 仕込んだバグ |
| --- | --- | --- |
| （既定） | `src/correct/java` | なし |
| `bug-boundary` | `src/bug-boundary/java` | 境界値のずれ：61日後も予約を受け付ける |
| `bug-transition` | `src/bug-transition/java` | 状態遷移の漏れ：完了（DONE）を確定（CONFIRMED）と同じ扱いにし、完了から取消できる |
| `bug-swallow` | `src/bug-swallow/java` | 例外の握りつぶし：予定表への予約がタイムアウトしても、ログ（警告）に出すだけで予約できたものとして保存する |

- 差し替えるのは `ReviewSchedulePlanner.java` と `ReviewStatus.java` の2つです。正しい実装との差分は `log/bug-diff.log` にあります（どれも1〜3行）。共通の部分は `src/main/java` にあります。
- フォルダを足すのに `build-helper-maven-plugin` を使っています。
- `bug-*` のプロファイルでは、直したテストが落ちることを見せるため、`maven.test.failure.ignore=true` でビルドを止めないようにしています（ログは `BUILD SUCCESS` で、`Tests run: …, Failures: n` に失敗の数が出ます）。
- 通ったテストもログに並ぶように、`ResultLogger`（JUnit の `TestWatcher`）が1件ごとに `[結果] 成功 v1 BadAssertionTest#…` の形で出力します。`junit-platform.properties` と `META-INF/services` で、すべてのテストクラスに自動で付きます。
- テストの「今日」は 2026-11-05（木）に固定しています（`support/Dates`）。使う日（1・4〜7・15・60・61・90日後）はすべて平日です。

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                          # → log/mvn-test.log（34件、すべて成功）
mvn -B test -Pbug-boundary           # → log/mvn-test-bug-boundary.log（34件中5件失敗）
mvn -B test -Pbug-transition         # → log/mvn-test-bug-transition.log（34件中3件失敗）
mvn -B test -Pbug-swallow            # → log/mvn-test-bug-swallow.log（34件中2件失敗）

# 観点3：BadSharedStateTest の2件目（@Tag("alone")）だけを流す
mvn -B test -Dtest=BadSharedStateTest -Dtest.groups=alone                  # → log/mvn-test-v3-alone.log（成功）
mvn -B test -Pbug-transition -Dtest=BadSharedStateTest -Dtest.groups=alone # → log/mvn-test-bug-transition-v3-alone.log（失敗）

# 観点5
mvn -B test -Pversion-mix            # → log/mvn-test-version-mix.log（コンパイルエラー）
mvn -B test -Pjakarta-mix            # → log/mvn-test-jakarta-mix.log（コンパイルエラー）
mvn -B test -Pjakarta-mix-javax-api  # → log/mvn-test-jakarta-mix-javax-api.log（36件中1件失敗）
mvn -B dependency:tree -Dverbose -Dincludes=jakarta.validation,javax.validation [-P…]
                                     # → log/mvn-dependency-tree-*.log
```

## 結果：観点1〜4（プロファイルごと）

| 観点 | テスト | 正しい実装 | bug-boundary | bug-transition | bug-swallow |
| --- | --- | --- | --- | --- | --- |
| v1 | `BadAssertionTest`：六十一日後は予約できない() | 成功 | 成功 | 成功 | 成功 |
| v1 | `BadAssertionTest`：取消すると取消済みになる() | 成功 | 成功 | 成功 | 成功 |
| v1 | `GoodAssertionTest`：六十一日後は先すぎるとして断られ予定表も見ない() | 成功 | **失敗** | 成功 | 成功 |
| v1 | `GoodAssertionTest`：取消すると取消済みとして保存される() | 成功 | 成功 | 成功 | 成功 |
| v1 | `GoodAssertionTest`：完了した予定は取消せず保存もしない() | 成功 | 成功 | **失敗** | 成功 |
| v2 | `BadControllerOnlyTest`：予約に失敗したら503() | 成功 | 成功 | 成功 | 成功 |
| v2 | `BadOverMockingTest`：六十一日後は先すぎる_spyで期間チェックを差し替え() | 成功 | 成功 | 成功 | 成功 |
| v2 | `BadOverMockingTest`：完了した予定は取消せない_審査予定をモックにする() | 成功 | 成功 | 成功 | 成功 |
| v2 | `GoodControllerTest`：予定表の予約に失敗したら503で保存もしない() | 成功 | 成功 | 成功 | **失敗** |
| v2 | `GoodRealLogicTest`：六十一日後は先すぎる() | 成功 | **失敗** | 成功 | 成功 |
| v2 | `GoodRealLogicTest`：六十日後は予約できる() | 成功 | 成功 | 成功 | 成功 |
| v2 | `GoodRealLogicTest`：完了した予定は取消せない() | 成功 | 成功 | **失敗** | 成功 |
| v3 | `BadSharedStateTest`：予約済みの予定は取消できる() | 成功 | 成功 | 成功 | 成功 |
| v3 | `BadSharedStateTest`：完了した予定は取消できない() | 成功 | 成功 | 成功 | 成功 |
| v3 | `GoodIsolatedTest`：予約済みの予定は取消できる() | 成功 | 成功 | 成功 | 成功 |
| v3 | `GoodIsolatedTest`：完了した予定は取消できない() | 成功 | 成功 | **失敗** | 成功 |
| v4 | `BadCoverageTest`：15 日後は予約できる | 成功 | 成功 | 成功 | 成功 |
| v4 | `BadCoverageTest`：90 日後は TOO_LATE | 成功 | 成功 | 成功 | 成功 |
| v4 | `BadCoverageTest`：予約に失敗したら例外() | 成功 | 成功 | 成功 | 成功 |
| v4 | `GoodCoverageTest`：DOCUMENT・INTERVIEW・ONSITE の 61 日後は TOO_LATE（3件） | 成功 | **失敗**（3件） | 成功 | 成功 |
| v4 | `GoodCoverageTest`：境界の内側（1・5・7日後と60日後）、準備日数の1日前（0・4・6日後）（9件） | 成功 | 成功 | 成功 | 成功 |
| v4 | `GoodCoverageTest`：予約に失敗したら例外で保存もしない() | 成功 | 成功 | 成功 | **失敗** |
| v5 | `JavaxFormTest`（2件） | 成功 | 成功 | 成功 | 成功 |

**ダメなテスト（`Bad…`）は、どのバグでも1件も落ちませんでした。** バグごとに、直したテストのどれかが落ちています。

### 失敗のメッセージ（どう検出したか）

| プロファイル | テスト | メッセージ |
| --- | --- | --- |
| bug-boundary | `GoodAssertionTest`：六十一日後は… | `Unexpected exception type thrown, expected: <…InvalidReviewDateException> but was: <…ReviewerUnavailableException>` |
| bug-boundary | `GoodRealLogicTest`・`GoodCoverageTest` の 61 日後 | `Expected …InvalidReviewDateException to be thrown, but nothing was thrown.` |
| bug-transition | `GoodAssertionTest`・`GoodRealLogicTest`・`GoodIsolatedTest` の「完了した予定は取消せない」 | `Expected …InvalidStatusTransitionException to be thrown, but nothing was thrown.` |
| bug-swallow | `GoodControllerTest` | `Status expected:<503> but was:<201>` |
| bug-swallow | `GoodCoverageTest`：予約に失敗したら… | `Expected …ReservationFailedException to be thrown, but nothing was thrown.` |

`GoodAssertionTest` の1件目のメッセージ（`but was: <…ReviewerUnavailableException>`）は、`BadAssertionTest` の「六十一日後は予約できない」が通った理由そのものです。61日後が期間のチェックを通り抜け、予定表のモックが既定で返す空のリストのために「担当できる人がいない」の例外が出ていました。`BadAssertionTest` はこれを親クラス（`ReviewScheduleException`）で受けているので通ります。

bug-swallow のログには、握りつぶしたときの警告（`警告: 予定表に予約を入れられませんでした: …`）が3回出ています。

### 観点3：1件だけ流したとき

| 実行 | `BadSharedStateTest`：完了した予定は取消できない() |
| --- | --- |
| クラスごと（4つのプロファイル） | どれも成功。1件目のテストで id=1 が取消済みになっているので、`confirm(1)` で例外が出て `cancel(1)` まで進まない |
| この1件だけ、正しい実装 | 成功（`cancel(1)` で例外） |
| この1件だけ、bug-transition | **失敗**：`Expected …InvalidStatusTransitionException to be thrown, but nothing was thrown.` |

## 結果：観点5

| プロファイル | 結果 |
| --- | --- |
| `version-mix` | コンパイルエラー。`パッケージorg.springframework.boot.test.contextは存在しません`・`…boot.test.mock.mockitoは存在しません`（`@SpringBootTest`・`@MockBean`）、`シンボルを見つけられません シンボル: クラス FieldSource 場所: パッケージ org.junit.jupiter.params.provider`（JUnit 5.11 の `@FieldSource`） |
| `jakarta-mix` | **コンパイルエラー**。`jakarta.validation-api` 3.0.2 を足すと、Hibernate Validator 6.2.3 が使う `jakarta.validation-api` 2.0.2 が `omitted for conflict with 3.0.2` で外れる。2.0.2 の中身は `javax.validation` のパッケージなので、`javax.validation` を使う `JavaxFormTest` も `パッケージjavax.validationは存在しません` になった |
| `jakarta-mix-javax-api` | javax の API を `javax.validation:validation-api` 2.0.1.Final（別の成果物）で入れている場合。コンパイルは通り、`JakartaFormTest` の「正しい入力は違反なし」は**成功**、「種類が空なら違反1件」は `expected: <1> but was: <0>` で失敗。jakarta の `@NotNull` は無視された。`JavaxFormTest` は2件とも成功 |

- 計画では `jakarta-mix` で「jakarta の注釈が黙って無視される」ことを見せる予定でした。実測ではコンパイルエラーになったので、原因（依存関係の調停）を確かめ、黙って無視される条件を `jakarta-mix-javax-api` で確かめました。
- 各 jar に入っているパッケージと、Hibernate Validator 6.2.3 の依存は `log/validation-api-jars.log` にあります。

| jar | 入っている `NotNull` |
| --- | --- |
| `jakarta.validation:jakarta.validation-api:2.0.2` | `javax/validation/constraints/NotNull.class` |
| `jakarta.validation:jakarta.validation-api:3.0.2` | `jakarta/validation/constraints/NotNull.class` |
| `javax.validation:validation-api:2.0.1.Final` | `javax/validation/constraints/NotNull.class` |

## 版の根拠

| ライブラリ | 版 | 根拠 |
| --- | --- | --- |
| Spring Framework | 5.3.20（`spring-framework-bom`） | 指示書の固定版 |
| JUnit | 5.10.2（`junit-bom`） | 指示書の固定版 |
| `javax.servlet-api` | 4.0.1（provided） | 指示書 3.2 |
| Mockito（`mockito-core`・`mockito-junit-jupiter`） | 4.5.1 | 11/19 と同じ。Spring 5.3.20 自身のビルドの版（build.gradle L201-205） |
| Jackson | 2.12.6（`jackson-bom`） | 11/17〜11/20 と同じ。Spring 5.3.20 のビルドの版（build.gradle L30） |
| Hibernate Validator ／ `jakarta.el` | 6.2.3.Final ／ 3.0.4（provided） | 11/17〜11/20 と同じ |
| `json-path` ／ `hamcrest` ／ `slf4j-jdk14` | 2.6.0 ／ 2.1 ／ 1.7.30 | 11/20 と同じ |
| `build-helper-maven-plugin` | 3.8.0 | 実装とテストのフォルダを足すため。Maven Central の公開日 2026-11-09（2週間以上前の最新） |
| `jakarta.validation-api`（観点5のプロファイルだけ） | 3.0.2 | 間違いの例。Jakarta Validation 3.0（jakarta 名前空間）。Maven Central の公開日 2022-05-26 |
| `javax.validation:validation-api`（`jakarta-mix-javax-api` だけ） | 2.0.1.Final | Spring 5.3.20 自身のビルドの版（[build.gradle L272](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L272)） |
| JDK ／ Maven | 17 ／ 3.10.0 | |
| 実行日 | 2026-11-25 | |
