# verify/11-11/exception

`11-11_午前_座学資料_例外とスタックトレース.md` の記述を確かめるプロジェクトです。JDK 17 と JUnit 5.10.2 だけを使います（Spring・DB は使いません）。

題材は「備品の貸出」で、Controller 風 → Service 風 → Repository 風の3層です。11/11 の演習（許可申請）の答えにならないよう、別の題材にしています。

## 構成

| クラス・ファイル | 役割 |
| --- | --- |
| `com.example.loan.repository.LoanRepository` | 貸出番号 99 で `SQLException`（checked）を投げる。範囲外の番号では `ArrayIndexOutOfBoundsException`（unchecked）になる |
| `com.example.loan.service.LoanService`・`LoanServiceException` | `SQLException` を、原因を付けて `LoanServiceException`（unchecked）に包み直す。比較用に、原因を付けない書き方と、握りつぶす書き方もある |
| `com.example.loan.web.LoanController` | `LoanServiceException` を、原因を付けて `IllegalStateException` に包み直す |
| `com.example.loan.verify.ExceptionChainTest`（test） | 包み直し・スタックトレース・原因のたどり方・悪い例 |
| `com.example.loan.verify.TryWithResourcesTest`（test） | try-with-resources と suppressed 例外 |
| `scenario/*.java` | checked 例外のコンパイルエラーを見るコード。`run.sh` で javac にかける（Maven のビルドには入れない） |

## 動かし方

```bash
bash run.sh   # → log/mvn-test.log、log/javac-checked.log
```

## 確かめたこと

テストは `[2-1]` のような番号（資料の節の番号）を付けて結果を出力します。スタックトレースは `[2-1] ---- printStackTrace ここから ----` と `ここまで` の間に、`printStackTrace` の出力をそのまま入れています（JUnit・Maven の行も含みます）。

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| javac | checked 例外を catch も throws もしない／ストリームのラムダの中で checked 例外を投げるメソッドを呼ぶ／try の中で投げられない checked 例外を catch する | 3つともコンパイルエラー。ラムダの場合は、外側のメソッドに `throws SQLException` があってもエラー（`log/javac-checked.log`） |
| 2-1 | 3層で包み直したときの `printStackTrace` | `IllegalStateException` → `Caused by: LoanServiceException` → `Caused by: SQLException`。原因の側は、包み直した側と共通の部分が `... 77 more`・`... 78 more` に省略される |
| 2-2 | `new RuntimeException(cause)` のメッセージ | `cause.toString()`（`java.sql.SQLException: connection refused`）になる |
| 2-3 | unchecked の例外 | 包まれずに Controller まで上がる（`catch (SQLException e)` に当たらない） |
| 3-1 | `getCause()` で一番奥までたどる | 3段（深さ 0〜2）。一番奥の最初のフレームは `LoanRepository.findBorrower(LoanRepository.java:10)` |
| 4-1 | リソース2つの close の順番 | `open A, open B, 本体, close B, close A` |
| 4-2 | 本体と close の両方で失敗 | 投げられるのは本体の例外。close の2つの例外は `getSuppressed()` に入り、`printStackTrace` では `Suppressed:` として出る |
| 4-3 | 2つ目のリソースの初期化で失敗 | 本体は実行されず、1つ目だけが close される |
| 4-4 | catch・finally の順番 | `本体, close A, catch, finally`（close のあとで catch） |
| 4-5 | 比較：finally で close する書き方 | close の例外で本体の例外が消える（`getSuppressed()` も空） |
| 5-1 | 原因を付けずに包み直す | `Caused by:` が出ず、`SQLException` の情報がなくなる |
| 5-2 | 握りつぶす（null を返す） | Controller で `NullPointerException: Cannot invoke "String.trim()" because "borrower" is null`。本当の原因（接続の失敗）はどこにも出ない |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | Temurin 17.0.20.1（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0 |
| ライブラリ | JUnit 5.10.2 |
