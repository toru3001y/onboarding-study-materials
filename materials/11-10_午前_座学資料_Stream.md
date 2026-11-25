# 11/10（火）午前 座学資料：Stream

午前の演習に入る前に読む資料です。`java.util.stream` のストリームが、どの順番で、どこまで処理を実行するかを扱います。午後の資料（Collector）で集計を書くための土台です。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 1 | パイプラインの形 | 10分 |
| 2 | 遅延評価と実行の順番 | 15分 |
| 3 | 短絡操作 | 10分 |
| 4 | 間違えやすい点 | 10分 |

- 各節に確認問題があります。解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Java SE 17 の API ドキュメント（Javadoc）
  - `[実測：verify/11-10/stream …]`：JDK 17 で確かめた結果。ログは `verify/11-10/stream/log/mvn-test.log` にあります。行番号はこのログの行です
- 例の題材は「備品」です（コード・名前・部署・在庫数）。演習の許可申請とは別の題材なので、そのまま写さずに、申請に置き換えて考えてください。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| 要素の流れを予想してから、答え合わせする | 2、3（予想の練習として、各節の確認問題を使ってください） |
| 中間操作の遅延評価と、短絡終端操作を確認する | 2、3 |
| 午後の集計の課題（`groupingBy`・`toMap`・`Optional`） | 午後の資料 |

スケジュールの午前の課題にある「Java-StreamAPI-Simulator」は外部のツールです。この資料では、そのツールの使い方や表示は扱っていません。この資料の実測は、ラムダが呼ばれた順番をリストに記録して出力する方法で行っています。

### 例のデータ

```java
record Equipment(String code, String name, String dept, int stock) {}

List<Equipment> equipments = List.of(
        new Equipment("PC-01", "ノートPC", "総務", 3),
        new Equipment("PJ-01", "プロジェクター", "営業", 0),
        new Equipment("PC-02", "ノートPC", "営業", 5),
        new Equipment("CM-01", "カメラ", "広報", 1));
```

---

## 1. パイプラインの形

### 何のための仕組みか

ストリームは、「どこから取り出すか（ソース）」「途中で何をするか（中間操作）」「最後に何を作るか（終端操作）」を1本につないで書くための仕組みです。この1本をパイプラインと呼びます [一次情報：Java SE 17 java.util.stream パッケージの説明 Stream operations and pipelines](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html#StreamOps)。

### 構文とルール

```java
List<String> names = equipments.stream()          // ソース
        .filter(e -> e.stock() > 0)               // 中間操作
        .map(Equipment::name)                     // 中間操作
        .collect(Collectors.toList());            // 終端操作
```

- パイプラインは、ソース（コレクション、配列、ジェネレーター関数など）、0個以上の中間操作（`filter`・`map` など）、1つの終端操作（`forEach`・`reduce` など）でできています [一次情報：同上]
- **中間操作は常に遅延（lazy）です。** `filter()` を呼んでも、その場では絞り込みは行われず、「たどったときに条件に合う要素を返す新しいストリーム」が作られるだけです。ソースをたどり始めるのは、終端操作を実行したときです [一次情報：同上]
- 終端操作を実行すると、そのパイプラインは使い終わった扱いになり、もう使えません。同じデータをもう一度たどるなら、ソースから新しいストリームを作ります [一次情報：同上]

### 実測

上のコードの `filter` と `map` のラムダの中で、呼ばれたことを記録しました。

| 時点 | 記録されたもの |
|---|---|
| `filter`・`map` まで書いて、終端操作を呼ぶ前 | なし（`[]`） |
| `collect` を呼んだあと | `filter PC-01, map PC-01, filter PJ-01, filter PC-02, map PC-02, filter CM-01, map CM-01` |

[実測：verify/11-10/stream log/mvn-test.log 36-38]

### 確認問題

**Q1-1.** 次のコードを実行すると、何が出力されますか。

```java
Stream<Equipment> s = equipments.stream()
        .filter(e -> {
            System.out.println("check " + e.code());
            return e.stock() > 0;
        });
System.out.println("done");
```

### 解答

**A1-1.** `done` だけです。終端操作がないので、`filter` のラムダは1回も呼ばれません（1節の実測の「終端操作を呼ぶ前」と同じ）。

---

## 2. 遅延評価と実行の順番

### 何のための仕組みか

遅延評価にすると、`filter` → `map` → 集計のような処理を、データを1回たどるだけでまとめて実行できます。途中の結果を全部ためておく必要もありません [一次情報：Java SE 17 java.util.stream パッケージの説明 Stream operations and pipelines](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html#StreamOps)（"filtering, mapping, and summing can be fused into a single pass on the data"）。

### 構文とルール

- 中間操作は、**状態を持たないもの**（`filter`・`map` など）と、**状態を持つもの**（`distinct`・`sorted` など）に分かれます [一次情報：同上]
- 状態を持たない操作は、要素を1つずつ、ほかの要素と関係なく処理できます [一次情報：同上]
- 状態を持つ操作は、結果を出す前に入力をすべて処理する必要があることがあります。たとえば並べ替えは、すべての要素を見るまで結果を1つも出せません [一次情報：同上]

### 実測

**状態を持たない操作だけのとき**（`filter` → `map` → `forEach`）は、1つの要素が最後まで進んでから、次の要素に移りました。`filter` で落ちた `PJ-01` は、`map` に進みません。

```
filter PC-01 → map PC-01 → forEach ノートPC
filter PJ-01
filter PC-02 → map PC-02 → forEach ノートPC
filter CM-01 → map CM-01 → forEach カメラ
```

[実測：verify/11-10/stream log/mvn-test.log 39]

**途中に `sorted`（在庫数の順）を入れたとき**は、4件すべての `filter` が先に呼ばれ、そのあと並べた順に `map` → `forEach` が呼ばれました。

```
filter PC-01, filter PJ-01, filter PC-02, filter CM-01
map CM-01 → forEach カメラ
map PC-01 → forEach ノートPC
map PC-02 → forEach ノートPC
```

[実測：verify/11-10/stream log/mvn-test.log 49]

つまり、`sorted` の前と後で、流れ方が変わります。前は全要素を `sorted` に渡し切るまで進み、後は1件ずつ流れます。

### 間違えやすい点

- **「`filter` を全件やってから `map` を全件やる」と考える。** 状態を持たない操作だけなら、要素ごとに最後まで進みます。ログを読むとき、この順番を前提にしないと混乱します。
- **`sorted` や `distinct` を、件数の多いストリームの先頭に置く。** その時点で全要素を処理するので、あとに `findFirst` や `limit` があっても、先に全件を見ます。絞り込める `filter` は前に置きます。

### 確認問題

**Q2-1.** 次のコードの出力の順番を予想してください（`equipments` は上の4件）。

```java
equipments.stream()
        .map(e -> { System.out.println("map " + e.code()); return e; })
        .filter(e -> { System.out.println("filter " + e.code()); return e.dept().equals("営業"); })
        .forEach(e -> System.out.println("forEach " + e.code()));
```

### 解答

**A2-1.** 要素ごとに `map` → `filter` と進み、営業の2件だけが `forEach` まで進みます [実測：verify/11-10/stream log/mvn-test.log 44]。

```
map PC-01, filter PC-01,
map PJ-01, filter PJ-01, forEach PJ-01,
map PC-02, filter PC-02, forEach PC-02,
map CM-01, filter CM-01
```

---

## 3. 短絡操作

### 何のための仕組みか

「条件に合う最初の1件」がほしいときは、全件を見る必要はありません。遅延評価なら、必要なところまでで止められます [一次情報：Java SE 17 java.util.stream パッケージの説明](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html#StreamOps)（"it is only necessary to examine just enough strings"）。

### 構文とルール

- **短絡（short-circuiting）操作**：中間操作なら、無限の入力から有限のストリームを作りうるもの（`limit` など）。終端操作なら、無限の入力でも有限の時間で終わりうるもの（`findFirst`・`anyMatch` など）です [一次情報：同上]
- 短絡操作がパイプラインにあることは、無限のストリームの処理が有限の時間で終わるための**必要条件ですが、十分条件ではありません** [一次情報：同上]。条件に合う要素が見つからなければ、`findFirst` は終わりません
- `allMatch` は、空のストリームでは true を返し、条件は評価されません [一次情報：Java SE 17 Stream#allMatch](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html#allMatch(java.util.function.Predicate))

### 実測

| 書き方 | 結果 | ラムダが呼ばれた回数 |
|---|---|---|
| `filter(営業か).findFirst()` | `PJ-01` | `filter` は2回（`PC-01`・`PJ-01`）。残りの2件は見ない |
| `anyMatch(在庫0か)` | true | 2回（2件目で true が出て止まる） |
| `allMatch(在庫ありか)` | false | 2回（2件目で false が出て止まる） |
| `noneMatch(在庫10超か)` | true | 4回（該当がないので全件を見る） |
| `Stream.iterate(1, n -> n + 1).filter(偶数か).limit(3)` | `[2, 4, 6]` | `filter` は6回。1から始まる無限のストリームでも止まる |
| 空のストリームの `allMatch` / `anyMatch` | true / false | ― |

[実測：verify/11-10/stream log/mvn-test.log 34-35、46-48、40-41、33]

### 間違えやすい点

- **空のリストに `allMatch` を使って「全部OK」と判定する。** 空なら true です。「1件以上あって、全部OK」なら、件数の確認を別に書きます。
- **無限のストリームに `limit` を付ければ必ず止まると考える。** `filter` の条件に合う要素が3件出てこなければ、`limit(3)` に届かず、止まりません。

### 確認問題

**Q3-1.** `equipments.stream().filter(e -> e.stock() > 10).findFirst()` で、`filter` のラムダは何回呼ばれますか。結果は何ですか。

**Q3-2.** 審査待ちの申請が0件のときに、`applications.stream().allMatch(a -> a.isChecked())` は何を返しますか。

### 解答

**A3-1.** 4回です。在庫が10を超える備品はないので、最後まで見ても見つからず、結果は `Optional.empty` です [実測：verify/11-10/stream log/mvn-test.log 50-51]。

**A3-2.** true です。空のストリームの `allMatch` は、条件を評価せずに true を返します。

---

## 4. 間違えやすい点

### 4.1 同じストリームを2回使う

ストリームは、中間操作か終端操作を1回だけ実行するものです。実装は、再利用を見つけたら `IllegalStateException` を投げてもよい、とされています（見つけられない場合もある） [一次情報：Java SE 17 Stream](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html)（"A stream should be operated on ... only once"）。

```java
Stream<Equipment> stream = equipments.stream();
long count = stream.count();
stream.collect(Collectors.toList());   // ここで例外
```

実測では、2回目で `java.lang.IllegalStateException: stream has already been operated upon or closed` になりました [実測：verify/11-10/stream log/mvn-test.log 45]。

ストリームをフィールドや変数に入れて使い回さず、必要なたびに `list.stream()` から作ります。

### 4.2 `peek` に処理を書かない

`peek` は、パイプラインのある地点を流れる要素を見るための、主にデバッグ用のメソッドです [一次情報：Java SE 17 Stream#peek](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html#peek(java.util.function.Consumer))。実装が要素の生成を省ける場合（`findFirst` のような短絡操作や、`count()` の例）は、省かれた要素に対して `peek` の処理は呼ばれません [一次情報：同上]。

`count()` は、ソースから件数を直接計算できるなら、パイプラインを実行しないことがあります。その場合、中間操作は1つも評価されません。Javadoc には、`List` の `stream().peek(System.out::println).count()` では何も出力されない、という例があります [一次情報：Java SE 17 Stream#count](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html#count())。

| 書き方 | 件数 | `peek` が呼ばれた回数 |
|---|---|---|
| `equipments.stream().peek(…).count()` | 4 | 0回 |
| `equipments.stream().filter(在庫ありか).peek(…).count()` | 3 | 3回 |
| `Stream.iterate(1, n -> n + 1).limit(4).peek(…).count()` | 4 | 4回 |
| `equipments.stream().peek(…).filter(在庫0か).map(…).findFirst()` | `PJ-01` | 2回 |

[実測：verify/11-10/stream log/mvn-test.log 30-32、42-43]

`peek`（や `map`）の中に、件数の加算や更新のような**副作用**を書くと、条件によって実行されたりされなかったりします。ストリームの操作に渡すラムダの副作用は、一般に推奨されません。特に断りがなければ、ラムダが必ず呼ばれる保証もありません [一次情報：Java SE 17 java.util.stream パッケージの説明 Side-effects](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html#SideEffects)。

### 確認問題

**Q4-1.** 次のコードの `audit` には、何件が記録されますか。

```java
List<String> audit = new ArrayList<>();
long n = equipments.stream()
        .peek(e -> audit.add(e.code()))
        .count();
```

### 解答

**A4-1.** 実測では0件でした（4.2節の表の1行目と同じ書き方）。`count()` が `List` の件数から直接計算し、パイプラインを実行しなかったためです。Javadoc は「実行しないことがある」としか書いていないので、何件記録されるかに頼るコードは書きません。記録が必要なら、`forEach` で書くか、ストリームを使わずに書きます。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| JDK・ビルド | Temurin 17.0.20.1、Maven 3.10.0 |
| ライブラリ | JUnit 5.10.2 |
| verify プロジェクト | `verify/11-10/stream`（`mvn test` 12件すべて成功） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| Java-StreamAPI-Simulator の使い方・表示 | 外部のツールで、一次情報を確認していない | ツールの説明を読み、この資料の2・3節の例を入れて、表示がログの順番と一致するかを見る |
| `count()` がパイプラインを省く条件（どのソース・中間操作なら省くか）の全体 | Javadoc は「省くことがある」とだけ書いている。実測したのは表の3通りだけ | 必要になったら、対象のソースと中間操作の組み合わせで同じように実測する。ただし、省かれるかどうかに頼るコードは書かない |

## 参照した一次情報

- Java SE 17 `java.util.stream` パッケージの説明：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html
- Java SE 17 `Stream`：https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/Stream.html
