# 11/10（火）午後 座学資料：Collector

午後の演習に入る前に読む資料です。Service 層で書くことの多い「変換して一覧にする」「グループごとに数える」「キーで引ける Map にする」と、結果が無いかもしれない値（`Optional`）を扱います。午前の資料（Stream）の続きです。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 1 | 変換して集める（`toList`） | 8分 |
| 2 | グループごとに数える（`groupingBy`・`counting`） | 12分 |
| 3 | 2つに分ける（`partitioningBy`） | 5分 |
| 4 | Map にする（`toMap`） | 10分 |
| 5 | `Optional` | 10分 |

- 各節に確認問題があります。解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Java SE 17 の API ドキュメント（Javadoc）、Java 言語仕様（JLS 17）
  - `[ソース：… Lx]`：実測に使った JDK（Temurin 17.0.20.1）に付いている `lib/src.zip` のソースの行番号
  - `[実測：verify/11-10/collector …]`：JDK 17 で確かめた結果。ログは `verify/11-10/collector/log/mvn-test.log` にあります。行番号はこのログの行です
- 例の題材は「備品の貸出」です。演習の許可申請とは別の題材なので、そのまま写さずに、申請に置き換えて考えてください。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| Entity→DTO 変換 | 1 |
| 部署別・状態別の件数集計（`groupingBy` + `counting`） | 2 |
| `partitioningBy` | 3 |
| `toMap` のキー重複時の例外とその回避 | 4 |
| `Optional` の扱い | 5 |
| `toMap` でキーが重複したときに何が起きるかを、Javadoc を根拠に説明できる | 4.1 |

### 例のデータ

```java
enum LoanStatus { REQUESTED, LENT, RETURNED, LOST }   // 申込中・貸出中・返却済・紛失

record Loan(int id, String equipmentCode, String dept, String borrower, LoanStatus status,
        LocalDate loanedOn, String note) {}           // note（備考）は null のことがある
```

| id | 備品 | 部署 | 借りた人 | 状態 | 貸出日 | 備考 |
|---|---|---|---|---|---|---|
| 1 | PC-01 | 総務 | 山田 | LENT | 11/02 | null |
| 2 | PJ-01 | 営業 | 鈴木 | RETURNED | 11/03 | 電球交換済み |
| 3 | PC-02 | 営業 | 佐藤 | LENT | 11/04 | null |
| 4 | CM-01 | 広報 | 高橋 | REQUESTED | 11/05 | null |
| 5 | PC-01 | 開発 | 伊藤 | RETURNED | 10/20 | 返却時に傷あり |
| 6 | PJ-01 | 総務 | 渡辺 | LENT | 11/06 | null |

備品 `PC-01`・`PJ-01` は2回ずつ貸し出されています。状態が `LOST`（紛失）の貸出はありません。

---

## 1. 変換して集める（`toList`）

### 何のための仕組みか

DB から取った Entity を、画面に返す DTO に詰め替えるのは、`map` で1件ずつ変換して、リストに集める処理です。

```java
record LoanRow(int id, String equipmentCode, String borrower, String statusLabel) {
    static LoanRow from(Loan loan) {
        return new LoanRow(loan.id(), loan.equipmentCode(), loan.borrower(), label(loan.status()));
    }
    // label は switch 式で状態を表示名にする（11/09 午前の資料の1節）
}

List<LoanRow> rows = loans.stream()
        .filter(l -> l.status() == LoanStatus.LENT)
        .map(LoanRow::from)
        .toList();
```

貸出中の3件（id 1・3・6）が `LoanRow` になりました [実測：verify/11-10/collector log/mvn-test.log 60-62]。

### 構文とルール：3つの集め方の違い

| 書き方 | 変更できるか | null の要素 | 一次情報 |
|---|---|---|---|
| `stream.toList()`（Java 16 から） | できない。変更するメソッドは必ず `UnsupportedOperationException` | 含められる（実装要件が `Collections.unmodifiableList(new ArrayList<>(Arrays.asList(this.toArray())))` と同等） | [Stream#toList](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html#toList()) |
| `collect(Collectors.toList())` | **保証なし**（型・変更できるかを保証しない） | ― | [Collectors#toList](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#toList()) |
| `collect(Collectors.toUnmodifiableList())`（Java 10 から） | できない | null を渡すと `NullPointerException` | [Collectors#toUnmodifiableList](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#toUnmodifiableList()) |

実測：

| 書き方 | 実装クラス | `add` | 備考が null の6件を集める |
|---|---|---|---|
| `stream.toList()` | `java.util.ImmutableCollections$ListN` | `UnsupportedOperationException` | null を含んだまま集まる |
| `Collectors.toList()` | `java.util.ArrayList` | 追加できた | null を含んだまま集まる |
| `Collectors.toUnmodifiableList()` | ― | ― | `NullPointerException` |

[実測：verify/11-10/collector log/mvn-test.log 30-38]

`Collectors.toList()` が `ArrayList` を返したのは、この JDK の実装の結果で、Javadoc は保証していません。あとから要素を足すなら、`Collectors.toCollection(ArrayList::new)` で型を指定します [一次情報：Collectors#toList](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#toList())（"if more control over the returned List is required, use toCollection(Supplier)"）。

### 間違えやすい点

- **`toList()` の結果に、あとから `add` する。** 実行時に `UnsupportedOperationException` です。コンパイルは通ります。
- **`toList()` と `Collectors.toUnmodifiableList()` を同じものだと思う。** どちらも変更できませんが、null の扱いが違います。

### 確認問題

**Q1-1.** `List<LoanRow> rows = loans.stream().map(LoanRow::from).toList();` のあとに、合計行を `rows.add(…)` で足すコードを書きました。何が起きますか。どう直しますか。

### 解答

**A1-1.** `UnsupportedOperationException` になります（1節の実測）。`collect(Collectors.toCollection(ArrayList::new))` で集めるか、合計行を DTO の一覧とは別の項目で返します。

---

## 2. グループごとに数える（`groupingBy`・`counting`）

### 何のための仕組みか

「部署ごとの件数」「状態ごとの件数」のように、キーで分けて集計する処理です。SQL の `GROUP BY` と `count(*)` に当たります。

### 構文とルール

```java
Map<String, Long> byDept = loans.stream()
        .collect(Collectors.groupingBy(Loan::dept, Collectors.counting()));
```

- `groupingBy(分類関数)` は、分類関数の結果をキーにして、`Map<K, List<T>>` を作ります。2つ目の引数に別の Collector（`counting()` など）を渡すと、キーごとの要素をその Collector でまとめます [一次情報：Collectors#groupingBy(Function)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#groupingBy(java.util.function.Function))
- **返る Map の型・変更できるか・順番は保証されません** [一次情報：同上]（"There are no guarantees on the type, mutability, serializability, or thread-safety of the Map or List objects returned"）。順番が要るなら、3引数の `groupingBy(分類関数, Map を作る関数, Collector)` で Map の型を指定します [一次情報：Collectors#groupingBy(Function, Supplier, Collector)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#groupingBy(java.util.function.Function,java.util.function.Supplier,java.util.stream.Collector))
- `counting()` の結果の型は **`Long`** です。要素がなければ0です [一次情報：Collectors#counting](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#counting())

### 実測

| 書き方 | 結果 |
|---|---|
| `groupingBy(Loan::dept, counting())` | `{広報=1, 総務=2, 開発=1, 営業=2}`（`HashMap`。値の型は `Long`） |
| `groupingBy(Loan::dept, TreeMap::new, counting())` | `{営業=2, 広報=1, 総務=2, 開発=1}` |
| `groupingBy(Loan::dept, mapping(Loan::id, toList()))` | `{広報=[4], 総務=[1, 6], 開発=[5], 営業=[2, 3]}` |

[実測：verify/11-10/collector log/mvn-test.log 78-80]

`TreeMap` の並びは、`String#compareTo` の順、つまり文字の Unicode の値の順です [一次情報：String#compareTo](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/String.html#compareTo(java.lang.String))。五十音順や、部署マスタの表示順ではありません。画面の並び順が決まっているなら、その順番で並べ直します。

### 0件のキーは出てこない

状態ごとの件数を、`EnumMap` で数えました。

```java
Map<LoanStatus, Long> byStatus = loans.stream()
        .collect(Collectors.groupingBy(Loan::status, () -> new EnumMap<>(LoanStatus.class), Collectors.counting()));
```

結果は `{REQUESTED=1, LENT=3, RETURNED=2}` で、**0件の `LOST` はキー自体がなく**、`get(LOST)` は null でした [実測：verify/11-10/collector log/mvn-test.log 58]。`groupingBy` は、要素から作ったキーしか作りません。

画面に「紛失 0件」を出すなら、すべての状態を回して、無いものを0で埋めます。

```java
Map<LoanStatus, Long> filled = new EnumMap<>(LoanStatus.class);
for (LoanStatus s : LoanStatus.values()) {
    filled.put(s, byStatus.getOrDefault(s, 0L));
}
// {REQUESTED=1, LENT=3, RETURNED=2, LOST=0}
```

[実測：verify/11-10/collector log/mvn-test.log 59]

### 分類のキーが null だと例外になる

分類関数が null を返すと、`NullPointerException: element cannot be mapped to a null key` になりました [実測：verify/11-10/collector log/mvn-test.log 73-77]。`Collectors` の中で、分類関数の結果に `Objects.requireNonNull` をかけているためです [ソース：JDK 17.0.20.1 src.zip Collectors.java L1142]。null になりうる項目（任意入力の分類など）でグループ分けするなら、先に `filter` で除くか、「未設定」のような値に置き換えます。

### 間違えやすい点

- **`counting()` の結果を `Map<String, Integer>` で受ける。** 型が合わずにコンパイルエラーです（`不適合な型: 推論変数Dには、不適合な等価制約Integer,Longがあります`） [実測：verify/11-10/collector log/javac-integer-count.log]。`Long` で受けます。
- **0件の状態も Map に入っていると思う。** `get` が null になり、`long` に代入すると `NullPointerException` です。
- **`groupingBy` の Map の順番を、画面の並び順として使う。** 順番は保証されません。

### 確認問題

**Q2-1.** 次のコードで、紛失（`LOST`）の件数を表示しようとしました。何が起きますか。

```java
Map<LoanStatus, Long> byStatus = loans.stream()
        .collect(Collectors.groupingBy(Loan::status, Collectors.counting()));
long lost = byStatus.get(LoanStatus.LOST);
```

### 解答

**A2-1.** 紛失の貸出が0件なら、`byStatus` に `LOST` のキーがなく、`get` は null です（2節の実測）。`Long` の null を `long` に代入するときのアンボクシングで `NullPointerException` になります。実測のメッセージは `Cannot invoke "java.lang.Long.longValue()" because the return value of "java.util.Map.get(Object)" is null` で、11/09 午前の資料の6節（Helpful NullPointerExceptions）の形でした [実測：verify/11-10/collector log/mvn-test.log 42-44]。`getOrDefault(LoanStatus.LOST, 0L)` を使うか、0件の状態を埋めた Map を作ります。

---

## 3. 2つに分ける（`partitioningBy`）

### 構文とルール

`partitioningBy(条件)` は、条件で要素を2つに分け、`Map<Boolean, List<T>>` を作ります。**返る Map には、`false` と `true` の両方のキーが必ずあります。** 片方に要素がなければ、値は空のリストです [一次情報：Collectors#partitioningBy(Predicate)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#partitioningBy(java.util.function.Predicate))。

### 実測

| 書き方 | 結果 |
|---|---|
| `partitioningBy(紛失か, mapping(Loan::id, toList()))` | `{false=[1, 2, 3, 4, 5, 6], true=[]}` |
| `partitioningBy(貸出中か, counting())` | `{false=3, true=3}` |
| 比較：`groupingBy(紛失か, counting())` | `{false=6}`（`true` のキーがない） |

[実測：verify/11-10/collector log/mvn-test.log 81-83]

「該当」「非該当」の2つに分けるなら、`groupingBy` で Boolean をキーにするより、`partitioningBy` を使います。0件の側のキーも必ずあるので、2節の「0件のキーがない」問題が起きません。

### 確認問題

**Q3-1.** 返却期限を過ぎた貸出と、過ぎていない貸出の件数を `Map<Boolean, Long>` で返します。過ぎた貸出が0件でも `get(true)` が0になるようにするには、`groupingBy` と `partitioningBy` のどちらを使いますか。

### 解答

**A3-1.** `partitioningBy(期限を過ぎたか, Collectors.counting())` です。`false` と `true` の両方のキーが必ずあり、0件の側は `counting()` の結果の0になります。紛失で試すと `{false=6, true=0}` でした [実測：verify/11-10/collector log/mvn-test.log 36]。

---

## 4. Map にする（`toMap`）

### 4.1 キーが重複したら例外

```java
Map<String, String> borrowerByEquipment = loans.stream()
        .collect(Collectors.toMap(Loan::equipmentCode, Loan::borrower));
```

2引数の `toMap(キーの関数, 値の関数)` は、**キーが重複すると（`equals` で等しいキーがあると）、集める処理を実行したときに `IllegalStateException` を投げます。** 重複がありうるなら、マージ関数を取る3引数の `toMap` を使うように、と Javadoc に書かれています [一次情報：Collectors#toMap(Function, Function)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#toMap(java.util.function.Function,java.util.function.Function))（"If the mapped keys contain duplicates (according to Object.equals(Object)), an IllegalStateException is thrown when the collection operation is performed"）。

実測では、`PC-01` が2回出てくるので、次の例外になりました。

```
java.lang.IllegalStateException: Duplicate key PC-01 (attempted merging values 山田 and 伊藤)
```

[実測：verify/11-10/collector log/mvn-test.log 54-57]

メッセージには、重複したキーと、ぶつかった2つの値が入ります [ソース：JDK 17.0.20.1 src.zip Collectors.java L133-138]。このメッセージの形は Javadoc には書かれていないので、メッセージの文字列でテストを書くのではなく、例外の型で確かめます。

**例外が出るのは、データに重複があったときだけです。** テストデータに重複がなければ、テストは通ってしまいます。キーにする項目が一意かどうかは、テーブルの制約（主キー・一意制約）で確かめます。

### 4.2 マージ関数で重複を解決する

3引数の `toMap(キーの関数, 値の関数, マージ関数)` は、キーが重複したとき、2つの値をマージ関数でまとめます [一次情報：Collectors#toMap(Function, Function, BinaryOperator)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html#toMap(java.util.function.Function,java.util.function.Function,java.util.function.BinaryOperator))。

| マージ関数 | 結果（`PC-01` の値） |
|---|---|
| `(a, b) -> a`（先に出てきたほう） | `山田`。Map は `HashMap` で、キーの順番は `{CM-01, PC-02, PJ-01, PC-01}` |
| `(a, b) -> a + "," + b` と `LinkedHashMap::new` | `山田,伊藤`。キーの順番は出てきた順 `{PC-01, PJ-01, PC-02, CM-01}` |
| 貸出日が新しいほうの `Loan` を残す | id 1（11/02）。id 5（10/20）より新しい |

[実測：verify/11-10/collector log/mvn-test.log 39-41]

```java
Map<String, Loan> latest = loans.stream()
        .collect(Collectors.toMap(Loan::equipmentCode, Function.identity(),
                (a, b) -> a.loanedOn().isAfter(b.loanedOn()) ? a : b));
```

**`(a, b) -> a` は、「どちらを残すか」を決めていない書き方です。** ストリームの順番（DB から取った順番）が変われば、残る値も変わります。11/27 の資料の「`ORDER BY` がないと順番は保証されない」と同じ問題です。業務の決まり（最新を残す、など）があるなら、それをマージ関数に書きます。

### 4.3 値が null だと例外になる

Javadoc には書かれていませんが、実測では、値の関数が null を返すと `NullPointerException` になりました。

| 書き方 | 例外が出た場所 |
|---|---|
| `toMap(Loan::id, Loan::note)` | `Collectors` の中の `Objects.requireNonNull`（値を Map に入れる前に null を確かめている） [ソース：JDK 17.0.20.1 src.zip Collectors.java L180] |
| `toMap(Loan::id, Loan::note, (a, b) -> a)` | `HashMap.merge`（マージ関数ありの `toMap` は `Map#merge` で値を入れる [ソース：同 Collectors.java L1672-1673]） |

[実測：verify/11-10/collector log/mvn-test.log 46-53]

`Map#merge` は、値が null なら `NullPointerException` を投げる、と Javadoc に書かれています [一次情報：Map#merge](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Map.html#merge(K,V,java.util.function.BiFunction))。キーが重複していなくても、値が null の要素が1つあれば例外です。任意入力の項目を値にするなら、null を空文字に置き換えるか、`Map` を作らずに DTO のリストで返します。

### 間違えやすい点

- **テストデータに重複がないので、2引数の `toMap` で通ってしまう。** 本番のデータで初めて `IllegalStateException` になります。
- **`(a, b) -> a` で「とりあえず」解決する。** どちらが残るかがデータの順番しだいになります。
- **値が null になりうる項目で `toMap` を使う。** キーの重複と関係なく `NullPointerException` です。

### 確認問題

**Q4-1.** 申請者 ID をキー、申請を値にした Map を、`Collectors.toMap(Application::applicantId, Function.identity())` で作っています。1人が2件申請しているデータで何が起きますか。根拠となる Javadoc の記述は何ですか。

### 解答

**A4-1.** 集める処理（`collect`）を実行したときに `IllegalStateException` になります。根拠は `Collectors#toMap(Function, Function)` の Javadoc の「キーが（`Object.equals` で）重複すると、集める処理を実行したときに `IllegalStateException` が投げられる。重複がありうるなら `toMap(Function, Function, BinaryOperator)` を使う」という記述です（4.1節）。1人に複数の申請がありうるなら、`toMap` ではなく `groupingBy(Application::applicantId)` で `Map<ID, List<申請>>` にするか、残す申請を決めるマージ関数を書きます。

---

## 5. `Optional`

### 何のための仕組みか

`Optional` は、主に**メソッドの戻り値**で、「結果がない」ことをはっきり表すためのものです。null を返すとエラーになりやすい場面で使います。`Optional` 型の変数そのものを null にしてはいけません [一次情報：Optional](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html)（API Note）。

### 構文とルール

| メソッド | 値があるとき | 値がないとき | 一次情報 |
|---|---|---|---|
| `Optional.of(v)` | `Optional` を作る | `v` が null なら `NullPointerException` | [of](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#of(T)) |
| `Optional.ofNullable(v)` | `Optional` を作る | 空の `Optional` | [ofNullable](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#ofNullable(T)) |
| `get()` | 値を返す | `NoSuchElementException`。Javadoc は `orElseThrow()` を勧めている | [get](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#get()) |
| `orElseThrow()`（Java 10 から） | 値を返す | `NoSuchElementException` | [orElseThrow](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#orElseThrow()) |
| `orElse(other)` | 値を返す | `other` を返す | [orElse](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#orElse(T)) |
| `orElseGet(supplier)` | 値を返す | `supplier` の結果を返す | [orElseGet](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html#orElseGet(java.util.function.Supplier)) |

実測：`Optional.of(null)` は `NullPointerException`、`Optional.ofNullable(null)` は `Optional.empty`、空の `get()`・`orElseThrow()` はどちらも `NoSuchElementException: No value present` でした [実測：verify/11-10/collector log/mvn-test.log 63-66]。

### `orElse` の引数は、値があっても計算される

```java
Optional<String> present = Optional.of("PC-01");
present.orElse(fallback());            // fallback() は呼ばれる
present.orElseGet(() -> fallback());   // fallback() は呼ばれない
```

値がある `Optional` で試すと、`orElse` に渡した `fallback()` は呼ばれ、`orElseGet` に渡したラムダは呼ばれませんでした。結果はどちらも `PC-01` です [実測：verify/11-10/collector log/mvn-test.log 45]。

これは `Optional` の特別な動きではなく、Java のメソッド呼び出しの決まりです。メソッドを呼ぶときは、先に引数の式を評価してから、メソッドの本体に制御が移ります [一次情報：JLS 17 15.12.4 Run-Time Evaluation of Method Invocation](https://docs.oracle.com/javase/specs/jls/se17/html/jls-15.html#jls-15.12.4)（"Second, the argument expressions are evaluated"）。代わりの値の計算が重い（DB を引く、例外を作るなど）なら、`orElseGet` を使います。

### ストリームの `findFirst` と null の要素

`findFirst` は、選んだ要素が null なら `NullPointerException` を投げます [一次情報：Stream#findFirst](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html#findFirst())。

`loans.stream().map(Loan::note).findFirst()` は、1件目の備考が null なので、`Optional.of` の中で `NullPointerException` になりました。先に `filter(n -> n != null)` を挟むと `Optional[電球交換済み]` です [実測：verify/11-10/collector log/mvn-test.log 67-71]。

### 空のストリームの集計

空のストリームでは、`groupingBy` は空の Map、`counting()` は0、`max` は `Optional.empty` になりました [実測：verify/11-10/collector log/mvn-test.log 72]。件数は0、最大値は「ない」で、型で区別されます。

### 間違えやすい点

- **`get()` を、値があるか確かめずに呼ぶ。** 空なら `NoSuchElementException` です。`orElseThrow()` で、意図して例外にすることをはっきり書くか、`orElse` などで代わりの値を決めます。
- **`orElse(重い処理())` と書く。** 値があっても、重い処理は毎回実行されます。
- **`Optional` 型のフィールドや引数を作る。** Javadoc は、主に戻り値で使うものとしています。

### 確認問題

**Q5-1.** 次のコードで、`findById` が値のある `Optional` を返したとき、`createDefault()` は呼ばれますか。

```java
Loan loan = repository.findById(id).orElse(createDefault());
```

### 解答

**A5-1.** 呼ばれます。`orElse` を呼ぶ前に、引数の `createDefault()` が評価されるためです（5節の実測と JLS 15.12.4）。値がないときだけ呼びたいなら、`orElseGet(this::createDefault)` と書きます。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| JDK・ビルド | Temurin 17.0.20.1、Maven 3.10.0。ソースの行番号は、この JDK の `lib/src.zip` のもの |
| ライブラリ | JUnit 5.10.2 |
| verify プロジェクト | `verify/11-10/collector`（`mvn test` 16件すべて成功） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| `toMap` で値が null のときの `NullPointerException`（4.3節）が、ほかの JDK 17 の実装でも同じか | Javadoc に記述がなく、根拠は Temurin 17.0.20.1 のソースと実測だけ | 使う JDK で同じテストを流す。いずれにしても、値が null になりうる項目で `toMap` を使わない |

## 参照した一次情報

- Java SE 17 `Collectors`：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Collectors.html
- Java SE 17 `Stream`（`toList`・`findFirst`）：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html
- Java SE 17 `Optional`：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html
- Java SE 17 `Map#merge`：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Map.html#merge(K,V,java.util.function.BiFunction)
- Java SE 17 `String#compareTo`：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/String.html#compareTo(java.lang.String)
- JLS 17 15.12.4 Run-Time Evaluation of Method Invocation：https://docs.oracle.com/javase/specs/jls/se17/html/jls-15.html#jls-15.12.4
- JDK 17.0.20.1（Temurin）の `lib/src.zip`：`java/util/stream/Collectors.java`、`java/util/HashMap.java`
