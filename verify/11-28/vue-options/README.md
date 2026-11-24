# verify/11-28/vue-options

11/28 の座学資料（[11-28_座学資料_Vue2.6のOptionsAPI.md](../../../materials/11-28_座学資料_Vue2.6のOptionsAPI.md)）で使った実測です。公式ガイド（`v2.vuejs.org`）は 2.7 の時点のものなので、資料のコード例と説明が `vue@2.6.12` でそのとおりに動くかを、版を合わせて確かめました。

- `data`・`computed`・`methods`・`watch` の違い（`computed` のキャッシュ、`watch` が呼ばれる時点と `immediate`）
- 親子のライフサイクルフックの順番
- props と `$emit`（prop の書き換え、イベント名の大文字・小文字、`@click="メソッド名"` に渡る引数）
- 資料に載せた2つの `.vue` を動かし、画面の操作ごとに、どの `methods` を通ってどの API を呼ぶか
- テンプレートの式に `?.` を書いたとき、2.6.12 のどこで止まるか

このプロジェクトは Maven ではなく Node.js のプロジェクトです（`pom.xml` がない）。そのため、ほかの verify と違って `mvn test` の対象になりません。11/22 と同じ扱いです。

## 構成

| パス | 内容 |
| --- | --- |
| `src/components/ReviewScheduleList.vue` | 親。審査予定の一覧と状態の絞り込み。`created` と `watch` で一覧を読み込み、子の `cancel` イベントで取り消しの API を呼ぶ |
| `src/components/ReviewScheduleRow.vue` | 子。1行分の表示。props で1件を受け取り、「取り消す」で `$emit('cancel', id)` |
| `src/api/reviewSchedules.js` | API を呼ぶ関数（`fetch`）。テストでは `fetch` を差し替える |
| `test/setup.mjs` | `node --import` で最初に読み込む。jsdom の `window`・`document` を置き、`.vue` のローダーを登録する |
| `test/vue-sfc-loader.mjs` | `.vue` を読み込む最小のローダー（下の「vue-loader との違い」） |
| `test/helpers.mjs` | Vue の警告を集める、`fetch` を差し替えて呼び出しを記録する、`methods` を包んで呼ばれた順を記録する |
| `test/01`〜`06-*.test.mjs` | 確かめたこと（下の表） |
| `log/npm-test.log` | `npm test` の出力（18件） |
| `log/environment.log` | Node.js・npm の版、入れたパッケージ、`npm audit` の要約 |

## 動かし方

```
cd verify/11-28/vue-options
npm ci
npm test
```

`node_modules/` はコミットしていません（リポジトリの `.gitignore` に追加）。版は `package.json` で固定し、`package-lock.json` もコミットしています。

## 依存パッケージと版を選んだ理由

| パッケージ | 版 | 理由 |
| --- | --- | --- |
| `vue` | 2.6.12 | 現場の版（指示書 1.1） |
| `vue-template-compiler` | 2.6.12 | `.vue` を分解する `parseComponent` と、テンプレートのコンパイルに使う。`vue` と同じ版でないと読み込み時にエラーになる（`node_modules/vue-template-compiler/index.js` の版の照合） |
| `@vue/component-compiler-utils` | 3.3.0 | vue-loader 15 が、`vue` 2.7 未満のときに使うテンプレートのコンパイラ（[vue-loader v15.11.1 lib/compiler.js L10-26](https://github.com/vuejs/vue-loader/blob/v15.11.1/lib/compiler.js#L10-L26)）。vue-loader 15.11.1 の依存は `^3.1.0` で、その範囲の最新が 3.3.0。`?.` の確認（`06`）だけに使う |
| `jsdom` | 29.1.1 | ブラウザの代わり。30.0.0〜31.0.1 は `engines` が `node ^22.22.2 \|\| ^24.15.0 \|\| >=26.0.0` で、手元の Node.js 24.14.0 が範囲外（`npm view jsdom@<版> engines`）。29.1.1 は 24.14.0 を含む中で最新（`>=24.0.0`、2026-04-30 公開） |

テストの実行には Node.js 組み込みの `node:test` を使い、テストのフレームワークは入れていません。

`npm audit` は、`vue`（ReDoS）、`vue-template-compiler`（XSS）、`postcss`（`@vue/component-compiler-utils` の依存）などで4件を報告します（`log/environment.log`）。2.6.12 に固定して確かめるためのプロジェクトなので、そのままにしています。

## vue-loader との違い

`test/vue-sfc-loader.mjs` は、vue-loader の代わりにテストのためだけに書いた最小のローダーです。

| | このプロジェクト | vue-loader 15 |
| --- | --- | --- |
| `.vue` の分解 | `vue-template-compiler` の `parseComponent` | 同じ。`@vue/component-compiler-utils` の `parse` 経由で `parseComponent` を呼ぶ（[vue-loader v15.11.1 lib/descriptorCache.js L33-39](https://github.com/vuejs/vue-loader/blob/v15.11.1/lib/descriptorCache.js#L33-L39)、[component-compiler-utils v3.3.0 lib/parse.ts L60](https://github.com/vuejs/component-compiler-utils/blob/v3.3.0/lib/parse.ts#L60)） |
| `<template>` | 文字列のまま `template` オプションに入れ、テストで使う Vue の完全ビルド（`vue/dist/vue.common.dev.js`）が実行時にコンパイルする | ビルドのときに描画関数にコンパイルし、`vue-template-es2015-compiler` で変換する（[component-compiler-utils v3.3.0 lib/compileTemplate.ts L156-163](https://github.com/vuejs/component-compiler-utils/blob/v3.3.0/lib/compileTemplate.ts#L156-L163)） |
| `<script>` | `export default` を書き換えて、そのまま ES Module として実行 | webpack の `.js` のルール（Babel など）も適用される（[Vue Loader「SFC Spec」Script](https://vue-loader.vuejs.org/spec.html#script)） |
| `<style>` | 使わない | CSS として処理する（`scoped` などは vue-loader の機能） |

この違いのため、テンプレートの `?.` は、このプロジェクトの読み込み方では動き、vue-loader 15 と同じ `compileTemplate` では止まります（`06`）。

## 確かめたことと結果（`log/npm-test.log`）

| テスト | 確かめたこと | 結果（ログの行） |
| --- | --- | --- |
| `01` | `computed` と `methods` の実行回数 | 作った直後 0 回。3回ずつ読むと `computed` 1回・`methods` 3回。依存する配列に1件足して2回読むと `computed` は2回目（L5-8） |
| `01` | コンポーネントの `data` をオブジェクトで書く | `Vue.extend` の時点で `The "data" option should be a function …`、インスタンスを作るときに `data functions should return an object` の警告。`data` に書いたプロパティは `undefined`（L9-12） |
| `01` | 作ったあとで足したプロパティ | `computed` は再計算されず、別の `data` のプロパティが変わったときに初めて反映（L13-15） |
| `02` | `watch` が呼ばれる時点 | 作った時点では呼ばれない。`immediate: true` は `created` より前に1回、古い値は `undefined`（L16-18） |
| `02` | 同じ tick で2回変える | 代入の直後は0回。`nextTick` のあとに1回だけ、`["DONE",""]`（L19-21） |
| `03` | 親子のライフサイクルフック | 親 `beforeCreate`・`created` →（`$mount`）→ 親 `beforeMount` → 子 `beforeCreate`〜`mounted` → 親 `mounted`。破棄は 親 `beforeDestroy` → 子 `beforeDestroy`・`destroyed` → 親 `destroyed`（L22-36） |
| `04` | 子で prop を書き換える | 警告 `Avoid mutating a prop directly …`。子の表示は変わるが親は変わらず、親が描き直すと親の値に戻る（L37-40） |
| `04` | 子でオブジェクトの prop の中身を書き換える | 親の状態も変わり、警告は0件（L41-42） |
| `04` | `$emit` の第2引数 | 親のメソッドの第1引数に渡る（L43-44） |
| `04` | イベント名の大文字・小文字 | `$emit('cancelSchedule')` は `@cancel-schedule` では受け取れず、`@cancelSchedule` で受け取れた（L45-46） |
| `04` | props の `type`・`required` | `Invalid prop: type check failed …`、`Missing required prop: "schedule"`（L47-49） |
| `05` | 画面を開く | 「読み込み中…」→ `load()` → `GET /api/review-schedules`。3行表示、週末1件、完了の行の「取り消す」は `disabled`（L50-54） |
| `05` | 状態を選ぶ | `load()` → `GET /api/review-schedules?status=SCHEDULED`（L55-57） |
| `05` | 「取り消す」を押す | `ReviewScheduleRow.onCancelClick(Event(click))` → `ReviewScheduleList.cancelSchedule(2)` → `POST /api/review-schedules/2/cancel` → `load()` → `GET`（L58-63） |
| `05` | API が 500 | 「審査予定を読み込めませんでした（HTTP 500）」が出て、表は消える（L64-65） |
| `06` | `vue-template-compiler` の `compile` に `?.` | エラーなし。描画関数に `schedule?.reviewDate` がそのまま入る（L66-68） |
| `06` | `@vue/component-compiler-utils` の `compileTemplate` に `?.` | `SyntaxError: Unexpected token (1:71)`。`&&` で書けば通る（L69-71） |
| `06` | 完全ビルドで `?.` | 動く（Node.js 24.14.0）（L72-75） |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| ホスト | Windows 11、Git Bash |
| Node.js | v24.14.0、npm 11.9.0 |
| `npm test` | 18件すべて成功（`log/npm-test.log`） |
