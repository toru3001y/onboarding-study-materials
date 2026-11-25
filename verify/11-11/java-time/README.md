# verify/11-11/java-time

`11-11_午後_座学資料_java.time.md` の記述を確かめるプロジェクトです。JDK 17 と JUnit 5.10.2 だけを使います（Spring・DB は使いません）。

題材は「備品の返却期限」です。11/11 の演習（申請日・審査期限）の答えにならないよう、別の題材にしています。

## 構成

| クラス | 役割 |
| --- | --- |
| `com.example.loan.DueDates` | 貸出日から1か月後の返却期限、`Clock` を受け取る期限切れの判定 |
| `com.example.loan.verify.JavaTimeTest`（test） | 資料の各節の実測 |

## 動かし方

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17' MAVEN_OPTS='-Dfile.encoding=UTF-8'
/c/tools/apache-maven-3.10.0/bin/mvn -B test > log/mvn-test.log 2>&1
```

## 確かめたこと

テストは `[2-1]` のような番号（資料の節の番号）を付けて結果を出力します。`log/mvn-test.log` でその番号を探してください。

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1-1 | 同じ時点（`2026-11-11T01:00:00Z`）を各型で表す | `OffsetDateTime` は `2026-11-11T10:00+09:00`、`ZonedDateTime` は `…[Asia/Tokyo]`、`LocalDateTime` は `2026-11-11T10:00` |
| 1-2 | 同じ `LocalDateTime` を +09:00 と UTC とみなす | 9時間ずれた別の時点になる |
| 1-3 | 夏時間の始まる日（ニューヨーク 2026-03-08 01:30）の1時間後 | `ZonedDateTime` は `03:30-04:00`、`OffsetDateTime` は `02:30-05:00` |
| 1-4 | `Asia/Tokyo` と `America/New_York` の、2026年以降の次の切り替え（`ZoneRules#nextTransition`） | 東京は null（直前の切り替えは 1951-09-09）。ニューヨークは 2026-03-08 |
| 2-1 | `plusMonths` の月末の丸め（`@ParameterizedTest`） | 1/31 + 1か月 = 2/28（うるう年は 2/29）、3/31 + 1か月 = 4/30、2/28 + 1か月 = 3/28 |
| 2-2 | 1か月ずつ2回足す／2か月を1回で足す | 1/31 から 3/28 と 3/31 で違う |
| 2-3 | うるう日と `plusYears`、`isLeapYear` | 2028-02-29 + 1年 = 2029-02-28、+ 4年 = 2032-02-29。2100年はうるう年でない。`LocalDate.of(2026, 2, 29)` は `DateTimeException` |
| 2-4 | 月末日 | `with(TemporalAdjusters.lastDayOfMonth())` と `lengthOfMonth()` |
| 3-1 | `Period.between` と `ChronoUnit.DAYS`・`MONTHS.between` | 1/31 → 3/1 は `P1M1D`（`getDays()` は1）、日数は29 |
| 4-1 | `2026/02/30` を `ResolverStyle` ごとに解析 | 既定は SMART で 2026-02-28、LENIENT は 2026-03-02、STRICT は例外。SMART でも 32日は例外。`ISO_LOCAL_DATE` は例外 |
| 4-2 | `yyyy` と `uuuu` を STRICT で使う | `yyyy/MM/dd` の STRICT は、正しい日付でも `Unable to obtain LocalDate from TemporalAccessor` |
| 4-3 | `MM/dd` と `M/d` | `MM/dd` は `2026/2/3` を解析できない。`M/d` は1桁・2桁どちらも解析できる |
| 4-4 | 曜日の `E` とロケール | この JVM の既定は `ja_JP` で `(水)`、`Locale.US` では `(Wed)` |
| 5-1 | 戻り値を捨てる | `due.plusDays(7)` のあとも `due` は変わらない |
| 5-2 | `LocalDateTime` に時差を付ける | `atOffset(+09:00)` と `atZone(Asia/Tokyo).toOffsetDateTime()` は同じ |
| 5-3 | 今日の日付とタイムゾーン | `2026-11-10T15:30:00Z` は東京では 11/11、UTC では 11/10。期限 11/10 を過ぎたかの判定が変わる |
| Q1-1・Q3-1・Q4-2 | 資料の確認問題の答え合わせ | `LocalDateTime.ofInstant(…, UTC)` は `01:00`。2026-01-31 → 2026-03-05 は `P1M5D`（`getDays()` は5、日数は33）。SMART で `2026/11/31` は 2026-11-30、`yyyy/MM/dd` の STRICT で `2026/11/30` は例外 |

`[4-2]` などの `Unable to obtain LocalDate from TemporalAccessor: {…}` の `{…}` の中の項目の並びは、実行ごとに違いました。

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | Temurin 17.0.20.1（`C:\pleiades\2026-09\java\17`）。既定のタイムゾーンは `Asia/Tokyo`、既定のロケールは `ja_JP`（log の `[5-3]`・`[4-4]`） |
| Maven | 3.10.0 |
| ライブラリ | JUnit 5.10.2 |
