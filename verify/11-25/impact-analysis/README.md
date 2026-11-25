# verify/11-25/impact-analysis

`11-25_座学資料_機能追加の進め方.md` の記述を確かめるプロジェクトです。題材は「審査予定」で、例として「審査予定の取り消し（状態 `CANCELLED` を足す）」を考えます。11/25 の演習（申請の差し戻し）の答えにならないよう、同じ形の別の機能にしています。

DB・Docker は使いません。Eclipse の画面も操作しません。Eclipse のコンパイラ（ECJ）とフォーマッタは、`C:\pleiades\2026-09\eclipse\plugins` の jar を直接呼んで動かしています。

## 構成

| パス | 中身 |
| --- | --- |
| `src/main/java/com/example/permit/schedule` | `ScheduleStatus`（enum）、`ReviewSchedule`（record）、`ScheduleStatusRule`（switch を4つの形で書いたもの）、`ReviewScheduleRepository` と `JdbcReviewScheduleRepository`、`ReviewScheduleService`、`ScheduleLabels`（`MessageSource` で表示名を引く）、業務エラーの `PermitBusinessException` とサブクラス2つ |
| `src/main/java/com/example/permit/schedule/web` | `ReviewScheduleController`、`BusinessExceptionHandler`（業務エラーを 404・409 の JSON にする）、`ScheduleResponse` |
| `src/main/resources` | `messages.properties`（表示名とエラー文言）、`db/schema.sql`（CHECK 制約と部分インデックス。DB には流さない） |
| `frontend/ScheduleBadge.vue` | 画面側の例（ビルドしない） |
| `src/test/java` | `InMemoryReviewScheduleRepository`（テスト用のフェイク）と、テスト4クラス（14件） |
| `scenario/step1-add-constant` | `ScheduleStatus` に `CANCELLED` を足しただけのファイル |
| `scenario/step2-fix-next-statuses` | step1 に加えて、`ScheduleStatusRule#nextStatuses` に `CANCELLED` を足したファイル |
| `ecj/*.prefs` | ECJ に渡す警告の設定（Eclipse の既定と、「default があっても警告」を On にしたもの） |
| `formatter/FormatWithWorkspaceSettings.java` | JDT の `CodeFormatter` で、ファイル全体を整形する（Ctrl+Shift+F の代わり） |
| `run.sh` | 実測をまとめて流し、`log/` に残す |

`ScheduleStatusRule` の4つの switch：

| 記号 | メソッド | 形 |
| --- | --- | --- |
| A | `nextStatuses` | switch 式・default なし |
| B | `displayOrder` | switch 式・default あり |
| C | `badgeColor` | 従来の switch 文・default なし |
| D | `isReviewerChangeable` | 従来の switch 文・default あり |

## 動かし方

Git Bash で実行します。

```bash
bash run.sh
```

`run.sh` は、変更前のテストのあと、`target/scenario/step1`・`step2` にソースを複製し、`scenario/` のファイルを重ねてビルドします。元の `src/` は書き換えません。差分の実測は、`target/diff-demo` に使い捨ての Git リポジトリを作って行います（名前・メールアドレス・改行コードの設定は `git -c` でそのコマンドだけに渡し、グローバルの設定は変えません）。

フォーマッタは、Eclipse のワークスペースの JDT の設定ファイル（`C:\pleiades\2026-09\workspace\.metadata\.plugins\org.eclipse.core.runtime\.settings\org.eclipse.jdt.core.prefs`）から `org.eclipse.jdt.core.formatter.*` を読みます（読むだけで、このリポジトリにはコピーしていません）。ほかの環境で動かすときは、`run.sh` の `WS_PREFS` を書き換えます。

## 確かめたこと

| ログ | 確かめたこと | 結果 |
| --- | --- | --- |
| `log/mvn-test.log` | 変更前のテスト | 14件すべて成功。`-Xlint:all` の警告なし。JSON の `status` は `"CONFIRMED"`（定数名の文字列） |
| `log/grep.log` | `git grep -n -w CONFIRMED` で見つかる行 | 20行。内訳は、宣言1行、Java のコードで定数を参照している行13行、文字列の中にあるだけの行6行（Vue 1行、SQL 3行（Java の文字列1行・`schema.sql` 2行）、properties 1行、テストの中の JSON の文字列1行） |
| `log/step1-compile.log` | 定数を足しただけでビルドする | javac のエラーは A の1件だけ（`switch式がすべての可能な入力値をカバーしていません`）。B・C・D はエラーも警告もない |
| `log/step2-test.log` | A を直してテストする | コンパイルは警告なしで通る。テストは15件中2件が失敗：表示名がない（`NoSuchMessageException: No message found under code 'schedule.status.CANCELLED'`）、既存のテストの期待値（`expected: <[CONFIRMED]> but was: <[CONFIRMED, CANCELLED]>`）。`CANCELLED` の値は、B が 9、C が `gray`、D が `false`（いずれも黙って default や初期値になる） |
| `log/javac-xlint-step2.log` | step2 を javac で直接 `-Xlint:all` でコンパイル | 出力なし（警告0件） |
| `log/ecj-step2-ide-default.log` | step2 を ECJ（Eclipse の既定の警告設定）でコンパイル | 警告1件：C（`The enum constant CANCELLED needs a corresponding case label in this enum switch on ScheduleStatus`） |
| `log/ecj-step2-pedantic.log` | 「default があっても警告」を On にした場合 | 警告6件：B・C・D。B と D は、`CANCELLED` だけでなく、変更前から default に任せていた定数（`DONE`・`CONFIRMED`）にも出る |
| `log/ecj-baseline-*.log` | 変更前のソースを ECJ で | 既定：0件。pedantic：3件（B の `DONE`、D の `CONFIRMED`・`DONE`） |
| `log/formatter.log`・`log/diff-2-formatted.log` | 3行の変更のあと、ファイル全体を Eclipse のフォーマッタで整形 | インデントが4スペースからタブに変わり、`git diff --stat` は 41 insertions / 41 deletions。`git diff -w --stat` では 3 / 3。`git diff --check` は行末の空白を1件報告し、終了コード 2 |
| `log/diff-1-change-only.log` | 整形する前の差分 | 3 insertions / 3 deletions |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| JDK | 17.0.20.1（`C:\pleiades\2026-09\java\17`） |
| Maven | 3.10.0 |
| ライブラリ | Spring Framework 5.3.20（`spring-webmvc`・`spring-jdbc`）、`javax.servlet-api` 4.0.1（provided）、Jackson 2.12.6（11/17 の mvc-api と同じ版）、JUnit 5.10.2 |
| Eclipse | Pleiades 2026-09（Eclipse 4.41.0）。ECJ は `org.eclipse.jdt.core.compiler.batch_3.46.150`、フォーマッタは `org.eclipse.jdt.core_3.47.50` |
| Git | 2.50.0.windows.2 |
| そのほか | `maven-dependency-plugin` 3.11.0（ECJ に渡すクラスパスを作るためだけに使う） |
