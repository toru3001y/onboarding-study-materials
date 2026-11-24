# 11/19（木）午後 座学資料：Mockito とスタブ

午後の演習に入る前に読む資料です。この資料で確かめるのは次の3点です。

- Mockito のモックが、スタブしていない呼び出しに**何を返すか**、スタブを書き間違えたときに**何が起きるか**（厳格なスタブ）
- 外部呼び出しを**インターフェースで切り出す**と、タイムアウトのような「外部が失敗したとき」のテストがどう書けるか
- 「モックの戻り値を assert しているだけ」のテストが、**壊れた実装でも通ってしまう**こと

午前の資料では、外部の予定表を手書きの代役（`FakeCalendarGateway`）に差し替えました。午後はそれを Mockito のモックに置き換えます。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 1 | `MockitoExtension`・`@Mock`・`@InjectMocks` | 8分 |
| 2 | `when`／`thenReturn`／`thenThrow` と、スタブしていないときの戻り値 | 7分 |
| 3 | `verify` と `ArgumentCaptor` | 7分 |
| 4 | 厳格なスタブ | 9分 |
| 5 | 外部呼び出しをインターフェースで切り出す設計と、タイムアウトのテスト | 8分 |
| 6 | 「モックの戻り値を assert しているだけ」のテスト | 6分 |

- 各節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：[Mockito 4.5.1 の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html)。節番号は `Mockito` クラスの Javadoc の番号です
  - `[ソース：mockito v4.5.1 …]`：Mockito 4.5.1 のソース（GitHub の `v4.5.1` タグ）。Maven Central の `-sources.jar` と同じ内容であることを確かめています
  - `[実測：verify/11-19/junit-mockito …]`：`mvn test` の結果。ログ（`log/mvn-test.log`、`log/mvn-test-failure-demo.log`）からコピーしています
- **Mockito の版は 4.5.1 にしました。** Spring Framework 5.3.20 自身のビルドが使っている版です [ソース：v5.3.20 build.gradle L201-205](https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle#L201-L205)。
  - 現場で Mockito を使っているか、使っているならどの版かは分かっていません（スケジュールの「現場に聞くこと」）。
  - スケジュールのリンク（`javadoc.io/.../latest/...`）は、いまは 5.24.0 の Javadoc を開きます。5 系では final クラスの扱いが変わっています（5節）。
  - `mockito-junit-jupiter` 4.5.1 の Javadoc は、javadoc.io にありませんでした。Maven Central の [`-javadoc.jar`](https://repo1.maven.org/maven2/org/mockito/mockito-junit-jupiter/4.5.1/mockito-junit-jupiter-4.5.1-javadoc.jar) と、GitHub のソースのコメントを読みました。
- 題材は午前と同じ「審査予定」です。外部の予定表は `ReviewerCalendarGateway`（担当者の照会 `findAvailableReviewers` と、予約 `reserve`）です。11/19 の演習（申請の `ApplicationGateway`）とは別にしています。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| 外部照会をインターフェースで切り出し、Service からはそのインターフェースだけを使う | 5 |
| `@Mock`、`when`/`thenReturn`/`thenThrow`、`verify`、`ArgumentCaptor` で差し替える | 1〜3 |
| 外部がタイムアウトしたときの振る舞いもテストする | 5 |
| 「モックの戻り値を assert しているだけのテスト」が1本もない | 6 |

---

## 1. `MockitoExtension`・`@Mock`・`@InjectMocks`

### 何のための仕組みか

`@Mock` を付けたフィールドに、モックを入れる仕組みです。JUnit 5 では、`mockito-junit-jupiter` の `MockitoExtension` を `@ExtendWith` で登録します [一次情報：Mockito Javadoc 45](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#45)、[9](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#9)。

### 構文とルール

```java
@ExtendWith(MockitoExtension.class)
class ReviewSchedulePlannerMockitoTest {

    @Mock
    ReviewerCalendarGateway gateway;

    @Captor
    ArgumentCaptor<Reservation> reservationCaptor;   // 3節

    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        planner = new ReviewSchedulePlanner(gateway, CLOCK);   // Clock はモックにしないので、自分で組み立てる
    }
}
```

`MockitoExtension` は次のことをします。

- 各テストの前（`beforeEach`）に、テストクラスのインスタンスの `@Mock` などのフィールドを初期化します。対象は `getAllInstances()` で取った全インスタンスです [ソース：mockito v4.5.1 MockitoExtension.java L141-157](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java#L141-L157)。実測では、外側のクラスの `@Mock` を `@Nested` の内側のテストから使えました [実測：verify/11-19/junit-mockito MockitoNestedTest]。
- 既定の厳格さは `STRICT_STUBS` です（4節） [ソース：同 L126-130](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java#L126-L130)。
- 各テストの後（`afterEach`）に、スタブの使われ方を確かめます（4節） [ソース：同 L181-187](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java#L181-L187)。
- テストのメソッドの引数に `@Mock` を付けても、モックを受け取れます [ソース：同 L69-94（クラスの Javadoc）](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java#L69-L94)。

`@InjectMocks` を付けたフィールドには、テスト対象のインスタンスが作られ、モックが注入されます [一次情報：InjectMocks の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/InjectMocks.html)。

- コンストラクタ注入、setter 注入、フィールド注入の順に試します。コンストラクタは、引数がいちばん多いものを使います。
- コンストラクタの引数に合うモックがなければ、**`null` を渡します**。どの方法でも注入できなくても、Mockito は失敗を報告しません。

`ReviewSchedulePlanner(ReviewerCalendarGateway, Clock)` に `@InjectMocks` を使うと、次のようになりました [実測：verify/11-19/junit-mockito InjectMocksTest]。

```
[inject] planner.gateway は @Mock と同じか -> true
[inject] planner.clock -> null
[inject] plan(...) の例外 -> java.lang.NullPointerException: clock
```

### 間違えやすい点

- **`@InjectMocks` は、注入できなかった引数を黙って `null` にします。** テストは `NullPointerException` で落ちますが、原因が注入だと気づきにくいです。モックにしない引数（`Clock` や設定値）があるクラスは、`@BeforeEach` で自分で `new` します。何が渡されているかがテストのコードに書かれるので、読みやすくもなります。
- `@ExtendWith(MockitoExtension.class)` を付け忘れると、`@Mock` のフィールドは `null` のままでした [実測：verify/11-19/junit-mockito MockitoWithoutExtensionTest]。`@Mock` などのアノテーションは、`MockitoAnnotations.openMocks` か、それを呼ぶランナー・ルール・拡張を通したときだけ処理されます [一次情報：Mockito Javadoc 9](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#9)、[21](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#21)。

### 確認問題

**Q1-1.** `ReviewSchedulePlanner(ReviewerCalendarGateway, Clock)` のテストで、`@Mock ReviewerCalendarGateway` と `@InjectMocks ReviewSchedulePlanner` を書きました。`Clock` はどうなりますか。テストは何で失敗しますか。

### 解答

**A1-1.** `Clock` には `null` が渡されます。`plan` の中の `LocalDate.now(clock)` で `NullPointerException: clock` になります [一次情報：InjectMocks の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/InjectMocks.html)、[実測：verify/11-19/junit-mockito InjectMocksTest]。

---

## 2. `when`／`thenReturn`／`thenThrow` と、スタブしていないときの戻り値

### 何のための仕組みか

モックの「この引数で呼ばれたら、これを返す（投げる）」を決めることを**スタブ**と言います。外部の予定表が「担当者がいる」「いない」「タイムアウトした」の場合を、本物を使わずに作れます。

### 構文とルール

```java
when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-02", "R-01"));
when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenThrow(new CalendarTimeoutException("..."));

// 戻り値が void のメソッドは when(...) に渡せないので、doThrow(...).when(モック) の形で書く
doThrow(new CalendarTimeoutException("...")).when(gateway).reserve(any());
```

- 一度スタブすると、何回呼んでも同じ値を返します。同じメソッド・同じ引数を何度もスタブしたら、最後のスタブが使われます [一次情報：Mockito Javadoc 2](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#2)。
- void のメソッドに例外を投げさせるには `doThrow` を使います [一次情報：Mockito Javadoc 5](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#5)、[12](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#12)。
- `any()` などの引数マッチャーを使うなら、**すべての引数を**マッチャーにします（`eq(...)` もマッチャーです） [一次情報：Mockito Javadoc 3](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#3)。

**スタブしていない呼び出しは、型ごとの既定値を返します** [ソース：mockito v4.5.1 ReturnsEmptyValues.java L96-156](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/stubbing/defaultanswers/ReturnsEmptyValues.java#L96-L156)。実測では次のとおりでした [実測：verify/11-19/junit-mockito MockitoBehaviorTest#スタブしていないメソッドの戻り値]。

| 戻り値の型 | 返った値 |
|---|---|
| `String`、`LocalDate`、record、配列 | `null` |
| `int`・`Integer` / `boolean` | `0` / `false` |
| `List`・`Collection` / `Set` / `Map` | 空の `LinkedList` / 空の `HashSet` / 空の `HashMap` |
| `Optional` / `Stream` / `Duration` | `Optional.empty` / 要素数 0 / `PT0S` |
| `toString()` | フィールド名（`probe`） |

`ReviewerCalendarGateway#findAvailableReviewers`（`List<String>` を返す）をスタブせずに呼ぶと、空の `LinkedList` が返りました [実測：同上]。

### 間違えやすい点

- **スタブを書き忘れても、`List` を返すメソッドは空のリストを返すので、例外になりません。** 「担当者がいない」場合と見分けがつきません。プランナーなら `ReviewerUnavailableException` になり、スタブの書き忘れなのか、仕様どおりなのかが分かりにくくなります。これを早く見つけるのが、4節の厳格なスタブです。
- **`throws` に書いていないチェック例外は、`thenThrow` に渡せません。** `findAvailableReviewers` に `thenThrow(new IOException(...))` を書くと、スタブを書いた時点で `MockitoException` になりました [実測：verify/11-19/junit-mockito MockitoBehaviorTest#宣言していないチェック例外はthenThrowに渡せない]。

  ```
  Checked exception is invalid for this method!
  Invalid: java.io.IOException: 接続できません
  ```

  Mockito は、`RuntimeException` と `Error` 以外の例外については、メソッドの `throws` に合うかを確かめています [ソース：mockito v4.5.1 AbstractThrowsException.java L42-56](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/stubbing/answers/AbstractThrowsException.java#L42-L56)、[InvocationInfo.java L68-77](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/stubbing/answers/InvocationInfo.java#L68-L77)。インターフェースの `throws` が、テストで作れる失敗の種類を決めます（5節）。

### 確認問題

**Q2-1.** `Optional<Reservation> findReservation(LocalDate date)` をスタブせずに呼ぶと、何が返りますか。`Reservation findReservationOrNull(LocalDate date)` ならどうですか。

### 解答

**A2-1.** `Optional.empty()` が返ります。`Reservation`（record）を返すメソッドなら `null` です [ソース：mockito v4.5.1 ReturnsEmptyValues.java L96-156](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/stubbing/defaultanswers/ReturnsEmptyValues.java#L96-L156)、[実測：verify/11-19/junit-mockito MockitoBehaviorTest]。

---

## 3. `verify` と `ArgumentCaptor`

### 何のための仕組みか

テスト対象が外部に**何を渡したか**を確かめます。プランナーの仕事の半分は「予定表に正しい予約を入れること」なので、戻り値だけでなく `reserve` に渡した引数も確かめます。

### 構文とルール

```java
verify(gateway).reserve(reservationCaptor.capture());     // 1回呼ばれたか（既定は times(1)）
Reservation sent = reservationCaptor.getValue();           // 渡された引数
assertEquals(new Reservation("R-02", DATE, ReviewKind.DOCUMENT), sent);

verify(gateway, never()).reserve(any());                   // 一度も呼ばれていないか
verifyNoInteractions(gateway);                              // モックに一度も触れていないか
```

- `ArgumentCaptor` は、`verify` で引数を捕まえ、後から assert するために使います。**スタブ（`when`）ではなく `verify` で使う**ことが勧められています。スタブで使うと、呼ばれなかったときに何も捕まらず、どこが悪いのか分かりにくくなるからです [一次情報：Mockito Javadoc 15](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#15)、[ArgumentCaptor の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/ArgumentCaptor.html)。
- `verify` は、引数を `equals` で比べます [一次情報：Mockito Javadoc 15](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#15)。`Reservation` は record なので、全部の項目が等しければ `equals` が `true` になります [一次情報：Java 17 Record#equals](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/Record.html#equals(java.lang.Object))。そのため、`verify(gateway).reserve(expected)` と書いても同じことを確かめられます。項目の一部だけを確かめたいときに、`ArgumentCaptor` を使います。
- 実測では、`reserve` に `Reservation[reviewerId=R-02, date=2026-11-20, kind=DOCUMENT]` が渡されました（予定表が返した順で最初の人） [実測：verify/11-19/junit-mockito ReviewSchedulePlannerMockitoTest]。

### 間違えやすい点

- **スタブした呼び出しを `verify` するのは、たいてい余計です。** 戻り値を使うコードなら、スタブが使われなければ別のところで失敗するからです [一次情報：Mockito Javadoc 2](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#2)。`verify` は、戻り値のない呼び出し（`reserve`）や、「呼ばれないこと」（`never()`）に使います。
- `verifyNoMoreInteractions` は、すべてのテストに書くものではありません。使いすぎると、仕様を必要以上に固定したテストになります。「呼ばれないこと」は `never()` のほうが意図を伝えます [一次情報：Mockito Javadoc 8](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#8)。

### 確認問題

**Q3-1.** 担当者がいないとき、プランナーは予約を入れてはいけません。これを確かめる1行を書いてください。

### 解答

**A3-1.** `verify(gateway, never()).reserve(any());` です [一次情報：Mockito Javadoc 7](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#7)、[実測：verify/11-19/junit-mockito ReviewSchedulePlannerMockitoTest#担当できる人がいなければ予約しない]。範囲外の日のように予定表に一度も触れないはずなら、`verifyNoInteractions(gateway)` です。

---

## 4. 厳格なスタブ

### 何のための仕組みか

スタブの書き間違い（使われないスタブ、引数の違うスタブ）を、テストの失敗として早く知らせる仕組みです。`MockitoExtension` の既定は `Strictness.STRICT_STUBS` です [一次情報：Strictness の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/quality/Strictness.html)、[Mockito Javadoc 40](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#40)、[ソース：mockito v4.5.1 MockitoExtension.java L126-130](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoExtension.java#L126-L130)。

### 構文とルール

`STRICT_STUBS` では、次の3つが起きます。

| 何が起きるか | いつ | 根拠 |
|---|---|---|
| 使われなかったスタブがあると `UnnecessaryStubbingException` | テストの後（`afterEach`）。**テストがほかの理由で失敗したときは報告しない** | [ソース：UniversalTestListener.java L63-70](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/junit/UniversalTestListener.java#L63-L70)、[DefaultMockitoSession.java L68-98](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/framework/DefaultMockitoSession.java#L68-L98) |
| スタブと**違う引数で**、テスト対象のコードから呼ばれると `PotentialStubbingProblem` | その呼び出しのとき | [ソース：DefaultStubbingLookupListener.java L37-64](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/junit/DefaultStubbingLookupListener.java#L37-L64) |
| 使われたスタブは、`verify` しなくても検証済みとして扱う | その呼び出しのとき | [ソース：同 L57-63](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/junit/DefaultStubbingLookupListener.java#L57-L63) |

わざと失敗させたテストの結果です [実測：verify/11-19/junit-mockito log/mvn-test-failure-demo.log StrictStubsFailureDemoTest]。

**不要なスタブ**：範囲外の日（プランナーは照会しない）なのに、`findAvailableReviewers` をスタブしました。テスト本体は成功し、その後 `MockitoExtension.afterEach` が投げました。

```
org.mockito.exceptions.misusing.UnnecessaryStubbingException: 

Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at com.example.permit.verify.StrictStubsFailureDemoTest.不要なスタブ(StrictStubsFailureDemoTest.java:40)
Please remove unnecessary stubbings or use 'lenient' strictness. More info: javadoc for UnnecessaryStubbingException class.
	at org.mockito.junit.jupiter.MockitoExtension.afterEach(MockitoExtension.java:186)
```

**引数の違うスタブ**：11/20 をスタブし、プランナーが 11/24 で照会しました。プランナーの中で投げられました。

```
org.mockito.exceptions.misusing.PotentialStubbingProblem: 

Strict stubbing argument mismatch. Please check:
 - this invocation of 'findAvailableReviewers' method:
    gateway.findAvailableReviewers(
    2026-11-24,
    DOCUMENT
);
    -> at com.example.permit.schedule.ReviewSchedulePlanner.plan(ReviewSchedulePlanner.java:50)
 - has following stubbing(s) with different arguments:
    1. gateway.findAvailableReviewers(
    2026-11-20,
    DOCUMENT
);
```

**ほかの理由で失敗したとき**：不要なスタブを書き、`assertEquals` もわざと失敗させると、`AssertionFailedError` だけが報告されました。

厳格さを下げる方法は、狭い順に、スタブごと（`lenient().when(...)`）、モックごと（`@Mock(lenient = true)`）、テストクラスごと（`@MockitoSettings(strictness = Strictness.LENIENT)`）です [一次情報：UnnecessaryStubbingException の Javadoc](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/exceptions/misusing/UnnecessaryStubbingException.html)、[ソース：mockito v4.5.1 Mock.java L108-113](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/Mock.java#L108-L113)、[MockitoSettings.java L27](https://github.com/mockito/mockito/blob/v4.5.1/subprojects/junit-jupiter/src/main/java/org/mockito/junit/jupiter/MockitoSettings.java#L27)。

### 間違えやすい点

- **`lenient()` を付けると、引数の違いは黙って既定値になります。** 11/20 を `lenient()` でスタブし、プランナーが 11/24 で照会すると、空のリストが返って `ReviewerUnavailableException`（担当者なし）になりました [実測：verify/11-19/junit-mockito StrictnessTest#lenientを付けると引数が違っても例外にならず既定値が返る]。エラーを消すために `lenient()` を付けると、2節の「書き忘れと仕様の区別がつかない」状態に戻ります。まずスタブの引数を直します。
- **`PotentialStubbingProblem` になるのは、テスト対象のコードから呼んだときだけです。** スタブと呼び出しが同じソースファイルにあると、引数が違っても問題として扱われません [ソース：DefaultStubbingLookupListener.java L66-86](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/junit/DefaultStubbingLookupListener.java#L66-L86)。実測でも、テストのメソッドから違う日で呼ぶと、例外にならず `[]` が返りました [実測：verify/11-19/junit-mockito StrictnessTest#テストのファイルから違う引数で呼んでもPotentialStubbingProblemにならない]。
- 「全部のテストで使うから」と `@BeforeEach` にスタブをまとめると、使わないテストで `UnnecessaryStubbingException` になります。スタブは、そのテストで使うものだけを、テストのメソッドの中に書きます。
- 厳格なスタブでは、使われたスタブは検証済みになるので、`verifyNoMoreInteractions` が通ります。`@Mock(lenient = true)` のモックでは同じテストが `NoInteractionsWanted` で失敗しました [実測：verify/11-19/junit-mockito ReviewSchedulePlannerMockitoTest#厳格なスタブでは使われたスタブは検証済みになる、StrictnessTest#寛容なモックでは使われたスタブも検証済みにならない]。

### 確認問題

**Q4-1.** テストを書いたら、`UnnecessaryStubbingException` で失敗しました。テストの assert はすべて通っています。何を疑いますか。

**Q4-2.** Q4-1 のテストに、わざと失敗する `assertEquals` を足しました。`UnnecessaryStubbingException` は報告されますか。

### 解答

**A4-1.** スタブしたメソッドが、テスト対象から呼ばれていないことです。たとえば、プランナーが照会より前の確認（範囲・土日）で例外にしているのに、照会のスタブを書いている場合です [実測：verify/11-19/junit-mockito log/mvn-test-failure-demo.log StrictStubsFailureDemoTest#不要なスタブ]。そのテストで本当に照会まで進むはずなら、テスト対象の分岐のほうを疑います。

**A4-2.** 報告されません。テストがほかの理由で失敗したときは、使われなかったスタブを報告しません [ソース：mockito v4.5.1 UniversalTestListener.java L63-70](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/junit/UniversalTestListener.java#L63-L70)、[実測：verify/11-19/junit-mockito log/mvn-test-failure-demo.log StrictStubsFailureDemoTest#ほかの理由で失敗したときは不要なスタブを報告しない]。

---

## 5. 外部呼び出しをインターフェースで切り出す設計と、タイムアウトのテスト

### 何のための仕組みか

外部（予定表のサービス、現場では仲介製品）の呼び出しを、テスト対象のクラスが直接書いていると、テストでは本物の外部につなぐしかありません。外部の呼び出しをインターフェースの向こうに置き、テスト対象からは**インターフェースだけ**を使う形にすると、テストでは代役（午前の手書きのクラス）やモックに差し替えられます。

```
ReviewSchedulePlanner ──使う──> ReviewerCalendarGateway（インターフェース）
                                     ↑ 実装
                 本物：HTTP で予定表のサービスを呼ぶクラス（このプロジェクトでは作らない）
                 テスト：FakeCalendarGateway（午前）、Mockito のモック（午後）
```

### 構文とルール

インターフェースには、**テスト対象が必要とすることだけ**を、業務の言葉で書きます。HTTP のステータスや外部の製品のクラスは、インターフェースに出しません。

```java
public interface ReviewerCalendarGateway {

    /**
     * その日に、その種類の審査を担当できる人の ID を返す。いなければ空のリスト。
     *
     * @throws CalendarTimeoutException 予定表の照会が時間内に終わらなかったとき
     */
    List<String> findAvailableReviewers(LocalDate date, ReviewKind kind);

    /** 予定表に予約を入れる。 */
    void reserve(Reservation reservation);
}
```

- タイムアウトは `CalendarTimeoutException`（`RuntimeException` の子クラス）で表すと、インターフェースの Javadoc に書きました。本物の実装は、HTTP のタイムアウトなどをこの例外に変えて投げる約束です。
- プランナーは `CalendarTimeoutException` を `ScheduleLookupFailedException` に包み、予約は入れません。

タイムアウトのテストは、`thenThrow` で例外を返すスタブを使います。

```java
@Test
void 照会がタイムアウトしたら原因を持った例外にして予約しない() {
    CalendarTimeoutException timeout = new CalendarTimeoutException("予定表の照会が 3000ms を超えました");
    when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenThrow(timeout);

    ScheduleLookupFailedException e = assertThrows(ScheduleLookupFailedException.class,
            () -> planner.plan(DATE, ReviewKind.DOCUMENT));

    assertSame(timeout, e.getCause());                     // 原因を捨てていないか
    assertEquals("担当者の予定を照会できませんでした: 2026-11-20", e.getMessage());
    verify(gateway, never()).reserve(any());              // 照会に失敗したら予約しない
}
```

実測では、cause に同じインスタンスの `CalendarTimeoutException` が入っていました [実測：verify/11-19/junit-mockito ReviewSchedulePlannerMockitoTest]。

```
[mockito] タイムアウトのスタブ -> com.example.permit.schedule.ScheduleLookupFailedException: 担当者の予定を照会できませんでした: 2026-11-20 / cause=com.example.permit.schedule.CalendarTimeoutException: 予定表の照会が 3000ms を超えました
```

### なぜインターフェースにするのか（Mockito 4.5.1 の場合）

- **Mockito 4.5.1 の既定では、final クラスをモックにできません。** 既定の MockMaker はサブクラスを作る方式（`ByteBuddyMockMaker`）で、final クラスは対象外です [ソース：mockito v4.5.1 DefaultMockitoPlugins.java L29-31](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/configuration/plugins/DefaultMockitoPlugins.java#L29-L31)、[SubclassByteBuddyMockMaker.java L160-187](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/creation/bytebuddy/SubclassByteBuddyMockMaker.java#L160-L187)。record（`Reservation`）をモックにしようとすると、次の例外になりました [実測：verify/11-19/junit-mockito MockitoBehaviorTest#recordはfinalなのでモックにできない]。

  ```
  Cannot mock/spy class com.example.permit.schedule.Reservation
  Mockito cannot mock/spy because :
   - final class
  ```

  外部の製品のクライアントが final クラスなら、そのままではモックにできません。final クラスもモックにする方法（`mock-maker-inline`）はありますが、4.5.1 では既定で無効です [一次情報：Mockito Javadoc 39](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html#39)。Mockito 5.0.0 からは、こちらが既定になりました [ソース：mockito v5.24.0 Mockito.java L189](https://github.com/mockito/mockito/blob/v5.24.0/mockito-core/src/main/java/org/mockito/Mockito.java#L189)、[DefaultMockitoPlugins.java L38-40](https://github.com/mockito/mockito/blob/v5.24.0/mockito-core/src/main/java/org/mockito/internal/configuration/plugins/DefaultMockitoPlugins.java#L38-L40)。**スケジュールのリンク（latest）の Javadoc を読むときは、この違いに注意します。**
- **final でないクラスはモックにできますが、インターフェースにする理由は残ります。** 実測では `mock(ReviewSchedulePlanner.class)` はモックにでき、`plan(...)` は `null` を返しました [実測：verify/11-19/junit-mockito MockitoBehaviorTest#finalでないクラスならモックにできる]。それでも外部の製品のクラスを直接モックにすると、その製品のメソッドや例外がテストに漏れます。製品を差し替えたり版を上げたりしたときに、テストまで書き直すことになります。
- **インターフェースの `throws` が、テストで作れる失敗を決めます。** 2節のとおり、`throws` にないチェック例外は `thenThrow` に渡せません。タイムアウトをチェック例外（たとえば `IOException` の仲間）で表すなら、インターフェースの `throws` に書きます。書かないなら、本物の実装で非チェック例外（`CalendarTimeoutException`）に変える、と決めます。どちらにするかを、インターフェースを切り出すときに決めます。

### 間違えやすい点

- **このテストは、本物のタイムアウトを確かめていません。** 確かめているのは「`CalendarTimeoutException` が来たら、プランナーがどう振る舞うか」だけです。本物の実装が、HTTP のタイムアウトを本当に `CalendarTimeoutException` に変えるかは、本物の実装のテストで確かめます。現場の仲介製品の呼び出しが、タイムアウトのときにどんな例外を投げるかは分かっていません（【未確認】の一覧）。
- インターフェースに `HttpResponse` や外部の製品の例外を出すと、テストでその型を作ることになり、切り出した意味が薄れます。

### 確認問題

**Q5-1.** `findAvailableReviewers` の宣言を変えずに、本物の実装が `java.net.SocketTimeoutException`（`IOException` の子クラス）を投げる場合を、`thenThrow(new SocketTimeoutException())` でテストしようとしました。どうなりますか。

### 解答

**A5-1.** スタブを書いた時点で `MockitoException`（`Checked exception is invalid for this method!`）になります。`SocketTimeoutException` はチェック例外で、メソッドの `throws` にないからです [ソース：mockito v4.5.1 AbstractThrowsException.java L42-56](https://github.com/mockito/mockito/blob/v4.5.1/src/main/java/org/mockito/internal/stubbing/answers/AbstractThrowsException.java#L42-L56)、[実測：verify/11-19/junit-mockito MockitoBehaviorTest#宣言していないチェック例外はthenThrowに渡せない（`IOException` で実測）]。そもそも `throws` に書いていないチェック例外は、本物の実装もそのまま投げられません（コンパイルエラー） [一次情報：JLS 17 11.2.3 Exception Checking](https://docs.oracle.com/javase/specs/jls/se17/html/jls-11.html#jls-11.2.3)。本物の実装の中で `CalendarTimeoutException` に変えて投げ、テストでは `thenThrow(new CalendarTimeoutException(...))` にします。

---

## 6. 「モックの戻り値を assert しているだけ」のテスト

### 何のための仕組みか

スタブに書いた値がスタブから返ることを確かめても、テスト対象については何も確かめていません。そのテストは、テスト対象が壊れていても通ります。今日の完了条件の「1本もない」は、これを避けるためのものです。

### 実測

わざと壊したプランナー（`BrokenReviewSchedulePlanner`）を用意しました。範囲も土日も確かめず、予定表に予約も入れず、担当者は固定の `R-99` を返します。これに2つのテストを動かしました [実測：verify/11-19/junit-mockito log/mvn-test-failure-demo.log MeaninglessTestDemoTest]。

```java
@Test
void モックの戻り値をassertしているだけのテスト() {
    when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

    planner.plan(DATE, ReviewKind.DOCUMENT);
    List<String> reviewers = gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT);

    assertEquals(List.of("R-01"), reviewers);   // スタブに書いた値が返ることを確かめているだけ
}

@Test
void プランナーの結果と外部への呼び出しを確かめるテスト() {
    when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

    Reservation result = planner.plan(DATE, ReviewKind.DOCUMENT);

    assertEquals(new Reservation("R-01", DATE, ReviewKind.DOCUMENT), result);
    verify(gateway).reserve(result);
}
```

| テスト | 壊れたプランナーでの結果 |
|---|---|
| モックの戻り値を assert しているだけ | **成功した** |
| プランナーの結果と外部への呼び出しを確かめる | 失敗した：`expected: <Reservation[reviewerId=R-01, date=2026-11-20, kind=DOCUMENT]> but was: <Reservation[reviewerId=R-99, date=2026-11-20, kind=DOCUMENT]>` |

1つ目のテストは、壊れたプランナーが照会しなくても、スタブをテスト自身が呼ぶので厳格なスタブにも引っかかりません。

### 見分け方

assert の「実際の値」がどこから来たかを見ます。

| 実際の値の出どころ | 何を確かめているか |
|---|---|
| テスト対象の戻り値・投げた例外 | テスト対象の振る舞い（意味がある） |
| `verify`・`ArgumentCaptor` で捕まえた、テスト対象がモックに渡した引数 | テスト対象の外部への呼び出し（意味がある） |
| **テストが `when` で書いた値を、テストがモックから取り出したもの** | **Mockito が動いていること（テスト対象とは関係ない）** |

同じ形の問題は、テスト対象そのものをモックにしたときにも起きます。`mock(ReviewSchedulePlanner.class)` の `plan(...)` は `null` を返しました [実測：verify/11-19/junit-mockito MockitoBehaviorTest#finalでないクラスならモックにできる]。テスト対象をモックにすると、本物のコードは1行も動きません。

### 間違えやすい点

- 「スタブした値が、テスト対象の戻り値にそのまま出てくる」テストも、半分はこれに近くなります。たとえば「予定表が `R-01` を返したら、結果の担当者は `R-01`」だけでは、「最初の人を選ぶ」規則を確かめられません。担当者を2人以上返すスタブにして、どちらが選ばれるかを確かめます（`ReviewSchedulePlannerMockitoTest` では `R-02, R-01` の順で返し、`R-02` を期待しています）。
- 11/23 には、AI に書かせたテストを「モックの戻り値を確かめているだけになっていないか」の観点でレビューします。上の表の3行目がないかを探します。

### 確認問題

**Q6-1.** 次のテストは、何を確かめていますか。

```java
when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenThrow(new CalendarTimeoutException("timeout"));
assertThrows(CalendarTimeoutException.class, () -> gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT));
```

### 解答

**A6-1.** 「`thenThrow` に書いた例外が、モックから投げられること」だけです。プランナーを呼んでいないので、プランナーがタイムアウトをどう扱うか（`ScheduleLookupFailedException` に包むか、予約しないか）は何も確かめていません。5節の例のように、`planner.plan(...)` を呼んで、その結果（例外の種類・cause）と `reserve` が呼ばれないことを確かめます。

---

## 実測した環境

| 項目 | バージョン |
|---|---|
| JDK | Temurin 17.0.20.1 |
| Maven | 3.10.0（maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1） |
| JUnit | 5.10.2（`junit-bom`） |
| Mockito | 4.5.1（`mockito-core`・`mockito-junit-jupiter`）。Byte Buddy 1.12.9、Objenesis 3.2 |
| OS | Windows 11 |
| 実測日 | 2026-11-24 |

実行のしかたとログは、`verify/11-19/junit-mockito/README.md` にあります。わざと失敗させたテストは `-P failure-demo` で動かしました（既定の `mvn test` には含めていません）。

## 【未確認】の一覧

| 事項 | 理由 | 確かめ方 |
|---|---|---|
| 現場で Mockito を使っているか、使っているならどの版か | 現場の情報がない（スケジュールの「現場に聞くこと」）。この資料は Spring 5.3.20 のビルドが使う 4.5.1 で作った | 現場の `pom.xml` で `mockito-core`・`mockito-inline`・`mockito-junit-jupiter` を探す。5 系なら、final クラスの扱い（5節）が変わる |
| Mockito 4.5.1 と JUnit 5.10.2 の組み合わせが公式にサポートされているか | 確かめていない。`mockito-junit-jupiter` 4.5.1 の pom が宣言している `junit-jupiter-api` は 5.8.2。この組み合わせで 82 件のテストが通ることだけを確かめた | Mockito のリリースノート・Issue で、JUnit 5.10 との互換性の記述を探す |
| 現場の仲介製品の呼び出しが、タイムアウトのときに投げる例外 | 現場の情報がない | 仲介製品のクライアントの Javadoc・ソースで、タイムアウト時の例外（チェック例外か、どのクラスか）を見る |

## 参照した一次情報

- Mockito 4.5.1 Javadoc（javadoc.io）：[`Mockito`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/Mockito.html)（2、3、5、7、8、9、12、15、21、39、40、45）、[`InjectMocks`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/InjectMocks.html)、[`ArgumentCaptor`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/ArgumentCaptor.html)、[`Strictness`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/quality/Strictness.html)、[`UnnecessaryStubbingException`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/exceptions/misusing/UnnecessaryStubbingException.html)、[`PotentialStubbingProblem`](https://javadoc.io/static/org.mockito/mockito-core/4.5.1/org/mockito/exceptions/misusing/PotentialStubbingProblem.html)
- `mockito-junit-jupiter` 4.5.1：[`-javadoc.jar`](https://repo1.maven.org/maven2/org/mockito/mockito-junit-jupiter/4.5.1/mockito-junit-jupiter-4.5.1-javadoc.jar)（`MockitoExtension`・`MockitoSettings`）、[pom](https://repo1.maven.org/maven2/org/mockito/mockito-junit-jupiter/4.5.1/mockito-junit-jupiter-4.5.1.pom)
- Mockito 4.5.1 ソース（GitHub `v4.5.1` タグ）：`MockitoExtension`、`MockitoSettings`、`Mock`、`DefaultMockitoSession`、`UniversalTestListener`、`DefaultStubbingLookupListener`、`ReturnsEmptyValues`、`DefaultMockitoPlugins`、`SubclassByteBuddyMockMaker`、`AbstractThrowsException`、`InvocationInfo`
  - https://github.com/mockito/mockito/tree/v4.5.1
- Mockito 5.24.0 ソース（GitHub `v5.24.0` タグ。5 系との違いの確認だけに使用）：`Mockito`、`DefaultMockitoPlugins`
- Java SE 17 API：[`Record#equals`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/Record.html#equals(java.lang.Object))
- Java Language Specification, Java SE 17 Edition：[11.2.3 Exception Checking](https://docs.oracle.com/javase/specs/jls/se17/html/jls-11.html#jls-11.2.3)
- Spring Framework 5.3.20 の `build.gradle`（Mockito の版の根拠）
  - https://github.com/spring-projects/spring-framework/blob/v5.3.20/build.gradle
