# verify/11-10/collector

`11-10_午後_座学資料_Collector.md` の記述を確かめるプロジェクトです。JDK 17 と JUnit 5.10.2 だけを使います（Spring・DB は使いません）。

題材は「備品の貸出」（`Loan`：貸出番号・備品コード・部署・借りた人・状態・貸出日・備考）です。11/10 の演習（許可申請の集計）の答えにならないよう、別の題材にしています。

## 構成

| クラス | 役割 |
| --- | --- |
| `com.example.loan.Loan` | 貸出（Entity に当たるもの）。備考 `note` は null のことがある |
| `com.example.loan.LoanStatus` | 状態（申込中・貸出中・返却済・紛失） |
| `com.example.loan.LoanRow` | 画面に返す1行（DTO に当たるもの）と、Entity からの変換 |
| `com.example.loan.verify.CollectorTest`（test） | 資料の各節の実測 |
| `scenario/IntegerCount.java` | `counting()` の結果を `Map<String, Integer>` で受けるコード。`run.sh` で javac にかけ、コンパイルエラーになることを見る（Maven のビルドには入れない） |

## 動かし方

```bash
bash run.sh   # → log/mvn-test.log、log/javac-integer-count.log
```

## 確かめたこと

テストは `[2-1]` のような番号（資料の節の番号）を付けて結果を出力します。`log/mvn-test.log` でその番号を探してください。データは6件で、備品 `PC-01`・`PJ-01` は2回ずつ貸し出されています。状態が「紛失」の貸出はありません。

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1-1 | `filter` → `map(LoanRow::from)` → `toList()` | 貸出中の3件が DTO になる |
| 1-2 | `Stream.toList()` と `Collectors.toList()` に `add` | `Stream.toList()` は `UnsupportedOperationException`。`Collectors.toList()` は追加できた（実装クラスは `ArrayList` だったが、Javadoc は型を保証していない） |
| 1-3 | null を含む要素を集める | `Stream.toList()` と `Collectors.toList()` は null を含んだまま集める。`Collectors.toUnmodifiableList()` は `NullPointerException` |
| 2-1 | `groupingBy(部署, counting())` | 値の型は `Long`。`HashMap` の順番は部署の並びと関係ない。`TreeMap::new` を渡すと、文字列の `compareTo` の順（`営業`・`広報`・`総務`・`開発`） |
| 2-2 | `groupingBy(状態, EnumMap, counting())` | 0件の「紛失」はキー自体がなく、`get` は null。0件を出すには、あとから足す |
| 2-3 | 分類のキーが null | `NullPointerException: element cannot be mapped to a null key` |
| 3-1 | `partitioningBy` | 該当0件でも `true=[]` のキーがある。同じ条件の `groupingBy` では `{false=6}` だけ |
| 4-1 | `toMap` でキーが重複 | `IllegalStateException: Duplicate key PC-01 (attempted merging values 山田 and 伊藤)` |
| 4-2 | マージ関数 | `(a, b) -> a` で先のもの、`LinkedHashMap::new` で出てきた順、比較して新しいほうを残す書き方 |
| 4-3 | `toMap` で値が null | 2引数の `toMap` は `Collectors` の中の `Objects.requireNonNull` で、マージ関数ありは `HashMap.merge` で `NullPointerException` |
| 5-1 | `orElse` と `orElseGet` | 値があっても `orElse` の引数は計算される。`orElseGet` のラムダは呼ばれない |
| 5-2 | `Optional` の例外 | `Optional.of(null)` は `NullPointerException`。空の `get()`・`orElseThrow()` は `NoSuchElementException: No value present` |
| 5-3 | `findFirst` が null の要素を選ぶ | `NullPointerException`（`Optional.of` の中） |
| 5-4 | 空のストリームの集計 | `groupingBy` は空の Map、`counting` は0、`max` は `Optional.empty` |
| Q2-1 | 0件の状態の件数を `long` で受ける | `NullPointerException: Cannot invoke "java.lang.Long.longValue()" because the return value of "java.util.Map.get(Object)" is null` |
| Q3-1 | `partitioningBy(紛失か, counting())` | `{false=6, true=0}` |
| javac | `counting()` の結果を `Map<String, Integer>` で受ける | コンパイルエラー（`不適合な型: 推論変数Dには、不適合な等価制約Integer,Longがあります`）。`log/javac-integer-count.log` |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | Temurin 17.0.20.1（`C:\pleiades\2026-09\java\17`）。ソースの行番号は、この JDK の `lib/src.zip` のもの |
| Maven | 3.10.0 |
| ライブラリ | JUnit 5.10.2 |
