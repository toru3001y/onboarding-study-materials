# verify/11-19/junit-mockito

`11-19_午前_座学資料_JUnit5.md` と `11-19_午後_座学資料_Mockitoとスタブ.md` の記述を確かめるプロジェクトです。Spring は使わず、JUnit 5.10.2 と Mockito 4.5.1 だけで確かめます（Spring のテスト支援は 11/20 で扱います）。

題材は、審査日を決めて担当者の予定表に予約を入れる `ReviewSchedulePlanner` です。11/19 の演習（申請の Service と `ApplicationGateway`）とは別にしています。

- 外部の予定表は、インターフェース `ReviewerCalendarGateway` で切り出しています。本物の実装は作らず、テストでは手書きの代役（`FakeCalendarGateway`）か Mockito のモックに差し替えます。
- プランナーの規則：
  - 予約できるのは「今日 + 種類ごとの準備日数（DOCUMENT 1日、INTERVIEW 5日、ONSITE 7日）」から「今日 + 60日」までです（両端を含む）。
  - 土日は予約できません。
  - 担当できる人が複数いれば、予定表が返した順で最初の人にします。
  - 照会がタイムアウト（`CalendarTimeoutException`）したら、`ScheduleLookupFailedException` に包みます。
- テストでは、今日を 2026-11-19（木）に固定しています（`Clock.fixed`）。

## 版の根拠

| ライブラリ | 版 | 根拠 |
| --- | --- | --- |
| JUnit | 5.10.2（`junit-bom`） | 指示書の固定版 |
| Mockito（`mockito-core`・`mockito-junit-jupiter`） | 4.5.1 | Spring Framework 5.3.20 自身のビルドが使っている版です（[build.gradle L201-205](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L201-L205)、[L351-352](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L351-L352)）。現場で使っている版は分かっていません（スケジュールの「現場に聞くこと」） |

- `mockito-junit-jupiter` 4.5.1 の pom は `junit-jupiter-api` 5.8.2 を runtime で宣言しています（[mockito-junit-jupiter-4.5.1.pom](https://repo1.maven.org/maven2/org/mockito/mockito-junit-jupiter/4.5.1/mockito-junit-jupiter-4.5.1.pom)）。このプロジェクトでは `junit-bom` 5.10.2 が版を決めるので、5.10.2 になりました（`log/mvn-dependency-tree.log`）。
- Mockito 4.5.1 と JUnit 5.10.2 の組み合わせが公式にサポートされているかは、確かめていません。この組み合わせで下の 82 件のテストが通ることは確かめています。
- Mockito 4.5.1 が使う Byte Buddy は 1.12.9、Objenesis は 3.2 でした（`log/mvn-dependency-tree.log`）。

## 確かめたこと（既定の `mvn test`。82件、すべて成功）

### JUnit 5（午前の資料）

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `LifecycleOrderTest` | 外側・内側・さらに内側の `@BeforeAll`・`@BeforeEach`・`@AfterEach`・`@AfterAll` とコンストラクタの順 | `@BeforeEach` は外側から内側へ、`@AfterEach` は内側から外側へ呼ばれた。内側のテストを1本動かすたびに、外側のインスタンスも新しく作られた（`外側#2`、`外側#3`）。内側の static `@BeforeAll` は、外側のインスタンスより先に呼ばれた |
| `NestedForgottenTest` | 内側のクラスに `@Nested` を付け忘れる | 内側のテストは動かなかった。警告も出ず、外側のテスト1件だけで成功した |
| `PerClassLifecycleTest` | 既定（PER_METHOD）と `@TestInstance(PER_CLASS)` で、インスタンスがいくつ作られるか | PER_METHOD はテストごとに新しいインスタンス（フィールドの `calls` は毎回 1）。PER_CLASS は1つで、`calls` が 1→2 と引き継がれた。PER_CLASS なら static でない `@BeforeAll` が動いた |
| `AssertionsTest` | `assertThrows` の戻り値、子クラスの例外、`assertThrowsExactly`、例外が出ないとき、違う例外のとき、try/catch での書き方、`assertAll` と `assertEquals` の並べ方 | 下の「失敗メッセージ」の表 |
| `ArgumentSourcesTest` | `@ValueSource`・`@CsvSource`（空文字・null・空白・`nullValues`・`textBlock`）・`@NullSource`・`@EmptySource`・`@NullAndEmptySource`・`@EnumSource`（`names`・`EXCLUDE`）・`@MethodSource`・表示名 | 下の「引数ソース」の表 |
| `ReviewSchedulePlannerTest` | `@Nested` で状態ごとにまとめたテスト。手書きの代役（`FakeCalendarGateway`）を使う | 13件成功。プランナーのすべての分岐（範囲内・担当者なし・タイムアウト・早すぎる・先すぎる・土日・null）を通る |

失敗メッセージ（外側の `assertThrows` で受け止めて表示した）：

| 書き方 | 結果 |
| --- | --- |
| `assertThrows(InvalidReviewDateException.class, ...)` | 投げられた例外が戻り値で返る。`getReason()`・`getLimit()`・`getMessage()` を確かめられる |
| `assertThrows(ReviewScheduleException.class, ...)` で、子クラスの `InvalidReviewDateException` が出る | 成功する |
| `assertThrowsExactly(ReviewScheduleException.class, ...)` で、子クラスが出る | `Unexpected exception type thrown, expected: <...ReviewScheduleException> but was: <...InvalidReviewDateException>` |
| 例外が出ない | `Expected ...InvalidReviewDateException to be thrown, but nothing was thrown.` |
| 違う例外（`NullPointerException`）が出る | `Unexpected exception type thrown, expected: <...InvalidReviewDateException> but was: <java.lang.NullPointerException>`。cause に元の例外が入る |
| try/catch で書き、`fail()` を書き忘れる | 例外が出なくても成功する |
| `assertAll("予約", 3つ)` のうち2つが失敗 | `予約 (2 failures)` に続けて2つの失敗が並ぶ |
| `assertEquals` を2つ並べ、どちらも失敗 | 1つ目の失敗で止まり、2つ目は実行されない |

引数ソース（`[args]` の行）：

| 書き方 | 渡された値 |
| --- | --- |
| `@CsvSource("apple, ''")` | `"apple"`, `""` |
| `@CsvSource("apple, ")` | `"apple"`, `null` |
| `@CsvSource("' apple ', banana")` | `" apple "`, `"banana"`（引用符の中の空白は残る） |
| `@CsvSource(" apple , banana")` | `"apple"`, `"banana"`（引用符の外の空白は削られる） |
| `@CsvSource(value = "apple, NIL", nullValues = "NIL")` | `"apple"`, `null` |
| `@CsvSource(textBlock = ...)` で `ReviewKind`・`LocalDate` の引数 | `DOCUMENT（ReviewKind）`, `2026-11-20（LocalDate）`。`#` の行は読み飛ばされた |
| `@NullSource @EmptySource @ValueSource(strings = {" ", "\t"})` | `null`、`""`、`" "`、`"\t"` の4回 |
| `@NullAndEmptySource` で `List<String>` を受け取る | `null`、`[]` の2回 |
| `@EnumSource(value = DayOfWeek.class, names = {"SATURDAY", "SUNDAY"})` | 2回。`mode = EXCLUDE` なら残りの5回 |
| 表示名（`name` を指定しない） | `[1] DOCUMENT, 2026-11-20` のように、番号と引数だけ（`-parameters` を付けていないので、引数名は出ない） |

### Mockito（午後の資料）

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `ReviewSchedulePlannerMockitoTest` | `when`/`thenReturn`/`thenThrow`、`doThrow`、`verify`・`never()`・`verifyNoInteractions`・`verifyNoMoreInteractions`、`ArgumentCaptor` | 6件成功。`reserve` に渡された引数は `Reservation[reviewerId=R-02, ...]`。タイムアウトのスタブでは、cause が同じインスタンスの `ScheduleLookupFailedException` になった |
| `MockitoBehaviorTest#スタブしていないメソッドの戻り値` | スタブしていないメソッドの既定値 | `String`・`LocalDate`・record・配列は `null`。`int`・`Integer` は `0`、`boolean` は `false`。`List`・`Collection` は空の `LinkedList`、`Set` は空の `HashSet`、`Map` は空の `HashMap`。`Optional.empty`、要素数 0 の `Stream`、`Duration` は `PT0S`。`toString()` はフィールド名（`probe`） |
| `MockitoBehaviorTest#recordはfinalなので…` | `mock(Reservation.class)` | `MockitoException`: `Cannot mock/spy class ...Reservation` / `Mockito cannot mock/spy because :` / ` - final class` |
| `MockitoBehaviorTest#finalでないクラスなら…` | `mock(ReviewSchedulePlanner.class)` | モックにできた（クラス名は `ReviewSchedulePlanner$MockitoMock$...`）。`plan(...)` は `null` を返した |
| `MockitoBehaviorTest#宣言していないチェック例外は…` | `throws` のないメソッドに `thenThrow(new IOException(...))` | `MockitoException`: `Checked exception is invalid for this method!` / `Invalid: java.io.IOException: 接続できません`。スタブを書いた時点で投げられた |
| `MockitoWithoutExtensionTest` | `@ExtendWith(MockitoExtension.class)` を付けずに `@Mock` を書く | フィールドは `null` のまま |
| `MockitoNestedTest` | 外側のクラスの `@Mock` を、`@Nested` の内側のテストから使う | モックが入っていた（`mockingDetails(gateway).isMock()` が `true`） |
| `InjectMocksTest` | `@InjectMocks` で、モックにしていない `Clock` がどうなるか | `gateway` には `@Mock` と同じインスタンスが入り、`clock` は `null` だった。`plan(...)` で `NullPointerException: clock`。エラーにはならず、黙って `null` が渡された |
| `StrictnessTest#テストのファイルから違う引数で…` | スタブと違う引数で、テストのファイルから直接呼ぶ | `PotentialStubbingProblem` にならず、既定値（`[]`）が返った |
| `StrictnessTest#lenientを付けると…` | `lenient().when(...)` で 11/20 をスタブし、プランナーが 11/24 で照会する | 例外にならず、既定値（空のリスト）が返り、`ReviewerUnavailableException`（担当者なし）になった |
| `StrictnessTest#寛容なモックでは…` と `ReviewSchedulePlannerMockitoTest#厳格なスタブでは…` | 使われたスタブを `verify` しないまま `verifyNoMoreInteractions` | 厳格なスタブでは通った。`@Mock(lenient = true)` では `NoInteractionsWanted`（`findAvailableReviewers` が `[?]`＝未検証として並ぶ） |

## わざと失敗させたテスト（`-P failure-demo`。7件中、失敗2・エラー4・成功1）

`@Tag("failure-demo")` を付けたクラスは、既定の `mvn test` では動きません（pom の `excludedGroups`）。`-P failure-demo` で、このタグのクラスだけを動かします。結果は `log/mvn-test-failure-demo.log`（BUILD FAILURE）です。

| テスト | 何をしたか | 結果 |
| --- | --- | --- |
| `StrictStubsFailureDemoTest#不要なスタブ` | 範囲外の日（照会しない）なのに `findAvailableReviewers` をスタブした | テスト本体は成功し、その後 `MockitoExtension.afterEach` が `UnnecessaryStubbingException` を投げた（`Unnecessary stubbings detected.` とスタブの行番号） |
| `StrictStubsFailureDemoTest#引数の違うスタブ` | 11/20 をスタブし、プランナーが 11/24 で照会した | プランナーの中（`ReviewSchedulePlanner.java:50`）で `PotentialStubbingProblem`（`Strict stubbing argument mismatch.`） |
| `StrictStubsFailureDemoTest#ほかの理由で失敗したときは…` | 不要なスタブを書き、`assertEquals` もわざと失敗させた | `AssertionFailedError` だけが報告され、`UnnecessaryStubbingException` は出なかった |
| `MeaninglessTestDemoTest#モックの戻り値をassertしているだけのテスト` | わざと壊したプランナー（`BrokenReviewSchedulePlanner`：範囲を確かめず、予約もせず、担当者は固定の `R-99`）に対して、スタブから返る値を assert した | **成功した** |
| `MeaninglessTestDemoTest#プランナーの結果と外部への呼び出しを確かめるテスト` | 同じ壊れたプランナーに対して、戻り値と `reserve` の呼び出しを確かめた | 失敗した（`expected: <Reservation[reviewerId=R-01, ...]> but was: <Reservation[reviewerId=R-99, ...]>`） |
| `ArgumentConversionFailureDemoTest#空の列をintで受け取る` | `@CsvSource("DOCUMENT, ")` を `int` で受け取る | `ParameterResolutionException` ← `ArgumentConversionException: Cannot convert null to primitive value of type int` |
| `ArgumentConversionFailureDemoTest#ありえない日付を…` | `"2026-11-31"` を `LocalDate` で受け取る | `ArgumentConversionException: Failed to convert String "2026-11-31" to type java.time.LocalDate` ← `DateTimeParseException` ← `DateTimeException: Invalid date 'NOVEMBER 31'` |

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                                   # → log/mvn-test.log（82件、BUILD SUCCESS）

# わざと失敗させるテストだけを動かす（BUILD FAILURE になる）
# Maven が出すテスト名（日本語）を UTF-8 で残すため、MAVEN_OPTS を付けた
MAVEN_OPTS='-Dfile.encoding=UTF-8' mvn -B test -P failure-demo   # → log/mvn-test-failure-demo.log

mvn -B dependency:tree -Dscope=test          # → log/mvn-dependency-tree.log
```

`mvn dependency:tree` の maven-dependency-plugin は版を固定しておらず、3.11.0 が使われました（`log/mvn-dependency-tree.log`）。

## 依存関係と環境

| 項目 | 値 |
| --- | --- |
| 依存 | `junit-jupiter` 5.10.2（`junit-bom`）、`mockito-junit-jupiter` 4.5.1（`mockito-core` 4.5.1 を含む） |
| プラグイン | maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1（11/13 以降の verify と同じ） |
| JDK | Temurin 17.0.20.1 |
| Maven | 3.10.0 |
| OS | Windows 11（ロケール ja_JP） |
| 実行日 | 2026-11-24 |
