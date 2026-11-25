# verify/11-10/stream

`11-10_午前_座学資料_Stream.md` の記述を確かめるプロジェクトです。JDK 17 と JUnit 5.10.2 だけを使います（Spring・DB は使いません）。

題材は「備品」（`Equipment`：コード・名前・部署・在庫数）です。11/10 の演習（許可申請）の答えにならないよう、別の題材にしています。

## 構成

| クラス | 役割 |
| --- | --- |
| `com.example.loan.Equipment` | 備品の record |
| `com.example.loan.verify.Trace`（test） | ラムダが呼ばれた順番を記録する |
| `com.example.loan.verify.StreamBasicsTest`（test） | 資料の各節の実測 |

## 動かし方

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17' MAVEN_OPTS='-Dfile.encoding=UTF-8'
/c/tools/apache-maven-3.10.0/bin/mvn -B test > log/mvn-test.log 2>&1
```

## 確かめたこと

テストは `[2-1]` のような番号（資料の節の番号）を付けて結果を出力します。`log/mvn-test.log` でその番号を探してください。データは4件（`PC-01` 在庫3、`PJ-01` 在庫0、`PC-02` 在庫5、`CM-01` 在庫1）です。

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1-1 | 終端操作の前と後 | `filter`・`map` を書いただけでは、ラムダは1回も呼ばれない。`collect` を呼んだ時点で呼ばれる |
| 2-1 | `filter` → `map` → `forEach` の順番 | 要素ごとに `filter` → `map` → `forEach` が続けて呼ばれる。`filter` で落ちた `PJ-01` は `map` に進まない |
| 2-2 | 途中に `sorted` を入れる | 4件すべての `filter` が先に呼ばれ、そのあと並べた順に `map` → `forEach` |
| 3-1 | `findFirst` | 2件目（`PJ-01`）で見つかり、残りの2件の `filter` は呼ばれない |
| 3-2 | `anyMatch`・`allMatch`・`noneMatch` | `anyMatch` は true が出た2件目で、`allMatch` は false が出た2件目で止まる。`noneMatch` は該当がないので4件すべてを見る |
| 3-3 | `Stream.iterate` の無限のストリームに `filter` と `limit(3)` | `[2, 4, 6]`。`filter` は6回だけ呼ばれる |
| 3-4 | 空のストリーム | `allMatch` は true、`anyMatch` は false |
| 4-1 | 同じストリームを2回使う | `IllegalStateException: stream has already been operated upon or closed` |
| 4-2 | `peek` のあとに `count()` | `list.stream().peek(…).count()` では `peek` が1回も呼ばれない。`filter` を挟むと3回、`Stream.iterate(…).limit(4)` では4回呼ばれる |
| 4-3 | `peek` のあとに `findFirst` | 見つかるまでの2件だけ `peek` が呼ばれる |
| Q2-1・Q3-1 | 資料の確認問題の答え合わせ | `map` → `filter` の順でも要素ごとに進む。見つからない `findFirst` は4件すべてを見て `Optional.empty` |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | Temurin 17.0.20.1（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0 |
| ライブラリ | JUnit 5.10.2 |
