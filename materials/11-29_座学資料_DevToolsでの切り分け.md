# 11/29（日） 座学資料：DevTools での切り分け

演習に入る前に読む資料です。今日の課題では、11/28 の画面を動かし、ブラウザの DevTools の Network パネルで、操作ごとに呼ばれる API・リクエスト・レスポンスを確かめます。申請管理アプリ側でわざとエラーを返し、画面にどう現れるかも見ます。完了条件は、動作確認でおかしな表示が出たときに、フロント側かバックエンド側かを Network パネルで切り分けられることです。

この資料では、そのための見方を次の順に扱います。

- Network パネルで記録を始める前の準備
- 1件のリクエストのどこを見るか
- 症状から、フロント側かバックエンド側かを決める表
- ブラウザを通さずにバックエンドだけで同じリクエストを送る方法
- Console と合わせて見る

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 前提：ドキュメントの版と、手元の Chrome | 2分 |
| 1 | 記録の準備 | 5分 |
| 2 | 1件のリクエストを読む | 8分 |
| 3 | 切り分けの表 | 10分 |
| 4 | バックエンドだけで同じリクエストを送る | 3分 |
| 5 | Console と合わせて見る | 2分 |

- 3・4節には確認問題があります。解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Chrome DevTools の公式ドキュメント（`developer.chrome.com/docs/devtools`）
  - `[ソース：… Lx-y]`：Vue 2.6.12 のソースの該当行（GitHub の `v2.6.12` タグ）
  - 11/17〜11/28 の資料で実測したことは、その資料の節を示します
- この資料では実測をしていません（指示書のとおり一次情報だけ）。DevTools の画面は Claude Code から操作できないためです。また、画面を動かしてエラーを見ること自体が今日の課題だからです。画面のボタンの名前や位置は、今日の演習で確かめてください。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| 操作ごとに呼ばれる API、リクエスト、レスポンスを Network パネルで確かめる | 1、2（11/28 の資料5節の表を使う） |
| 申請管理アプリ側でわざとエラーを返し、画面にどう現れるかを見る | 3、5 |
| おかしな表示が出たとき、フロント側かバックエンド側かを Network パネルで切り分けられる | 3、4 |

---

## 0. 前提：ドキュメントの版と、手元の Chrome

Chrome DevTools のドキュメントには版の区別がなく、ページごとに最終更新日が書かれているだけです。この資料で使ったページの最終更新日は次のとおりです。

| ページ | 最終更新日 |
|---|---|
| [Inspect network activity](https://developer.chrome.com/docs/devtools/network)（Network パネルの入門） | 2024-10-14 |
| [Network features reference](https://developer.chrome.com/docs/devtools/network/reference)（Network パネルの詳しい説明） | 2024-07-16 |
| [Open Chrome DevTools](https://developer.chrome.com/docs/devtools/open) | 2018-12-14 |
| [Console overview](https://developer.chrome.com/docs/devtools/console) | 2024-09-21 |
| [Console features reference](https://developer.chrome.com/docs/devtools/console/reference) | 2019-04-18 |

手元の Chrome は 158.0.8127.37 です（レジストリの `HKCU\Software\Google\Chrome\BLBeacon` の `version`）。ドキュメントは手元の版より前に書かれているので、メニューの名前や位置が違うことがあります（【未確認】）。現場の動作確認でどのブラウザを使うかも【未確認】です。

---

## 1. 記録の準備

### 開き方

- `F12` か `Ctrl + Shift + I` で、最後に使ったパネルが開きます。`Ctrl + Shift + J` なら Console が開きます [一次情報：Open Chrome DevTools「Open panels with shortcuts」](https://developer.chrome.com/docs/devtools/open#shortcuts)。
- そこから Network タブを選びます [一次情報：Inspect network activity「Open the Network panel」](https://developer.chrome.com/docs/devtools/network#open)。

### 操作する前にしておくこと

| すること | 理由 | 根拠 |
|---|---|---|
| **DevTools を開いてから操作する** | DevTools は、開いている間のリクエストだけを記録する。開く前に起きたリクエストは残らない | [一次情報：Network features reference「Record network requests」](https://developer.chrome.com/docs/devtools/network/reference#record)、[一次情報：Inspect network activity「Open the Network panel」](https://developer.chrome.com/docs/devtools/network#open) |
| **Preserve log** にチェックを入れる | ページを読み込み直しても、それまでのリクエストを残す（画面の遷移や再読み込みで消えない） | [一次情報：Network features reference「Save requests across page loads」](https://developer.chrome.com/docs/devtools/network/reference#preserve-log) |
| **Disable cache** にチェックを入れる | ブラウザのキャッシュを使わない。2回目以降の読み込みはキャッシュから返ることがあるので、初めて開いたときと同じ状態で確かめる。チェックしている間は、通常の再読み込みでもキャッシュを使わない | [一次情報：Network features reference「Disable the browser cache」](https://developer.chrome.com/docs/devtools/network/reference#disable-cache)、[一次情報：Open Chrome DevTools「reload the page with or without cache」](https://developer.chrome.com/docs/devtools/open#reload-options) |
| **Fetch/XHR** で絞り込む | 画面の JS が呼んだ API だけが表示される（JS・CSS・画像を外す） | [一次情報：Network features reference「Filter requests by type」](https://developer.chrome.com/docs/devtools/network/reference#filter-by-type) |
| **Method** 列を足す | 既定の列は Name・Status・Type・Initiator・Size・Time・Waterfall で、HTTP メソッドの列がない。表の見出しを右クリックして Method（必要なら Path・URL）を足す | [一次情報：Network features reference「View a log of requests」「Add or remove columns」](https://developer.chrome.com/docs/devtools/network/reference#requests) |
| 操作の前に **Clear** する | 1つの操作で出たリクエストだけを見られる | [一次情報：Network features reference「Clear requests」](https://developer.chrome.com/docs/devtools/network/reference#clear) |

`Ctrl + E` で記録を止められます。止めたまま操作すると何も記録されないので、記録のボタンの状態も確かめてください [一次情報：Network features reference「Stop recording network requests」](https://developer.chrome.com/docs/devtools/network/reference#stop-recording)。

---

## 2. 1件のリクエストを読む

Requests 表の行（Name 列）をクリックすると、そのリクエストの詳細がタブで出ます [一次情報：Inspect network activity「Inspect a resource's details」](https://developer.chrome.com/docs/devtools/network#details)。

| 見るところ | 分かること | 根拠 |
|---|---|---|
| 表の **Status** 列 | HTTP のステータスコード（200、404 など）。ほかに、CORS で失敗したときの `CORS error`、ヘッダーの設定が誤っているときの `(blocked:origin)`、`(failed)` とそれに続くエラーメッセージ、が出ることがある | [一次情報：Network features reference「View a log of requests」](https://developer.chrome.com/docs/devtools/network/reference#requests) |
| **Headers** タブ | General・Response Headers・Request Headers。General では、ステータスコードの横に読める形の説明が出る | [一次情報：Network features reference「View HTTP headers」](https://developer.chrome.com/docs/devtools/network/reference#headers) |
| **Payload** タブ | 送ったクエリ文字列とフォームデータ。既定では URL デコードした形で見える | [一次情報：Network features reference「View request payload」](https://developer.chrome.com/docs/devtools/network/reference#payload) |
| **Response** タブ | 返ってきた本文そのもの | [一次情報：Network features reference「View a response body」](https://developer.chrome.com/docs/devtools/network/reference#response) |
| **Preview** タブ | 本文を表示した形。API がエラーを HTML で返したときに読みやすい | [一次情報：Inspect network activity「Inspect a resource's details」](https://developer.chrome.com/docs/devtools/network#details) |
| 表の **Initiator** 列 | 何がそのリクエストを出したか。JS の関数が出したときは、ソースの該当行へのリンクになる。マウスを乗せると、そこに至るスタックトレースが見える | [一次情報：Network features reference「View a log of requests」](https://developer.chrome.com/docs/devtools/network/reference#requests)、[一次情報：同「View the stack trace that caused a request」](https://developer.chrome.com/docs/devtools/network/reference#initiator-stack-trace) |
| **Timing** タブ | 時間の内訳。**Waiting (TTFB)** は最初の1バイトが届くまでで、サーバーが応答を作る時間を含む | [一次情報：Network features reference「Timing breakdown phases explained」](https://developer.chrome.com/docs/devtools/network/reference#timing-explanation) |

11/17 の資料で見たとおり、Boot を使わない現場の構成では、400 の本文が Tomcat の HTML のエラーページになりました（11/17 午前の資料0節・3節）。Response タブでは HTML のソースが並ぶだけなので、Preview タブのほうが読みやすくなります。

### 11/28 の画面に当てはめる

11/28 の資料5節の表（操作ごとの呼び出し順）が、Network パネルで見えるはずのリクエストの一覧になります。

| 操作 | Network パネルで見えるはずのもの |
|---|---|
| 画面を開く | `GET /api/review-schedules` |
| 状態で「予定」を選ぶ | `GET /api/review-schedules?status=SCHEDULED`（Payload タブにクエリ文字列 `status=SCHEDULED`） |
| 2行目の「取り消す」を押す | `POST /api/review-schedules/2/cancel` のあとに `GET /api/review-schedules` |

演習の申請一覧の画面でも、先にこの形の表をコードから作っておき、Network パネルの記録と1行ずつ照らし合わせます。表と記録が合わないところが、調べる場所です。

現場の画面で、Initiator のリンクやスタックトレースがどのファイルを指すか（ビルドされたあとの JS か、元の `.vue` か）は【未確認】です。

---

## 3. 切り分けの表

おかしな表示が出たら、その操作のリクエストを Network パネルで探し、上から順に当てはめます。

| Network パネルで見えたこと | 判断 | 次に見るところ |
|---|---|---|
| 操作したのに、Fetch/XHR に行が増えない | **フロント側**。リクエストが出ていない | テンプレートの `@click` → `methods` → API の関数（11/28 の資料5節の手順）。Console に例外が出ていないか（5節） |
| 行はあるが、URL・メソッド・クエリ・送った値が、API の仕様と違う | **フロント側**。リクエストの組み立てが違う | Headers・Payload タブと、API を呼ぶ関数 |
| 送ったものは仕様どおりで、4xx が返っている | **バックエンド側**。受け付け方が仕様と違う | Response・Preview タブの本文と、バックエンドのログ。400 なら、ログの `Resolved [...]` の行（11/17 午前の資料1節） |
| 5xx が返っている | **バックエンド側** | Response タブの本文と、バックエンドのログの `Caused by:`（11/26 の資料1節） |
| 200 で、Response の中身も正しいのに、表示が違う | **フロント側**。受け取ったあとの処理か表示が違う | `computed`・テンプレート。Console の `[Vue warn]`（5節） |
| 200 だが、Response の中身（件数・値）が違う | **バックエンド側** | SQL とその条件（11/24・11/27） |
| Status が `CORS error`・`(blocked:origin)` | CORS で失敗したか、ヘッダーの設定が誤っている（ドキュメントの説明）。フロントとバックエンドのオリジンが違う構成なら、**バックエンド側**の CORS の設定を見る | 11/18 午前の資料4節（CORS）。Console の CORS のエラー（5節） |
| Status が `(failed)` とエラーメッセージ | リクエストが失敗した。理由は続くメッセージに出る | メッセージを読む。バックエンドが動いているか、4節の方法で直接呼んで確かめる |
| 行が終わらない、Timing の **Waiting (TTFB)** が長い | **バックエンド側**で応答を作るのに時間がかかっている | バックエンドのログ。ブレークポイントで止めていないか（11/26 の資料4節では、止めている間は `curl` に応答が返らなかった） |

この表の根拠は次のとおりです。

- Status 列の値：[一次情報：Network features reference「View a log of requests」](https://developer.chrome.com/docs/devtools/network/reference#requests)
- TTFB がサーバーの処理時間を含むこと：[一次情報：Network features reference「Timing breakdown phases explained」](https://developer.chrome.com/docs/devtools/network/reference#timing-explanation)
- Network パネルの主な使い道が、リソースが本当に送受信されているかの確認と、1件のヘッダー・本文の確認であること：[一次情報：Inspect network activity「When to use the Network panel」](https://developer.chrome.com/docs/devtools/network#overview)
- 「仕様と違う」の判断：API の仕様（設計書）と比べます。現場の API の仕様書がどこにあるかは【未確認】です。

### 間違えやすい点

- **画面にエラーが出ていない ≠ API が成功した。** 11/28 の例の画面は、API のエラーを `catch` してメッセージを表示します。エラーをどう表示するか（表示しないか）は画面のコードしだいです。まず Status 列を見ます。
- **Status が 4xx でも、フロント側のことがある。** 4xx は、送ったものをバックエンドが受け付けなかったという意味です。先に Payload タブで、送ったものが仕様どおりかを確かめてから判断します。
- **404 は、URL の違いか、配備の違い。** URL がフロント側のコードどおりなら、バックエンドのマッピングか、WAR のコンテキストパス（11/22 の資料2節）を見ます。

### 確認問題

1. 申請管理アプリで、一覧の API がわざと 500 を返すようにしました。画面は「読み込めませんでした」と表示しています。Network パネルのどこを見れば、これがバックエンド側の問題だと言えますか。次に何を見ますか。
2. 状態で絞り込んでも一覧が変わりません。Network パネルには `GET /api/review-schedules` が 200 で出ていて、`?status=…` が付いていません。どちら側の問題ですか。

### 解答

1. Status 列の `500` です。Response タブで本文を読み、次にバックエンドのログの `Caused by:` を見ます（11/26 の資料1節）。
2. フロント側です。リクエストの組み立てが違います。11/28 の例なら、`v-model="status"` → `watch` の `status` → `load()` → `fetchReviewSchedules(this.status)` の順に、値が渡っているかを見ます。

---

## 4. バックエンドだけで同じリクエストを送る

Network パネルで見えたリクエストを、ブラウザを通さずに送り直すと、同じ応答が返るかどうかでフロント側とバックエンド側を分けられます。

- 同じ応答が返る → バックエンドだけで再現するので、バックエンド側
- 返らない → ブラウザから送ったときにだけ起きるので、フロント側か、ブラウザの条件（Cookie、CORS など）

Requests 表の行を右クリックし、**Copy** から次のどれかを選びます [一次情報：Network features reference「Copy a request…to the clipboard」](https://developer.chrome.com/docs/devtools/network/reference#copy)。

| メニュー | 中身 |
|---|---|
| Copy as cURL | cURL のコマンド |
| Copy as PowerShell | PowerShell のコマンド |
| Copy as fetch | `fetch()` の呼び出し |
| Copy response | レスポンスの本文 |

ブラウザの中で値を変えて送り直したいときは、右クリックの **Edit and resend as fetch** で、Console に `fetch()` の形で入るので、編集して Enter を押します [一次情報：Network features reference「Edit and resend a request」](https://developer.chrome.com/docs/devtools/network/reference#replay-xhr)。

### 注意

- コピーしたコマンドに、Cookie や認証のヘッダーが入るかどうかはドキュメントに書かれていません（【未確認】）。ただし、HAR（すべてのリクエストを保存する形式）のコピーには「sanitized」（Cookie・Set-Cookie・Authorization を外したもの）と「with sensitive data」の2種類があります [一次情報：同](https://developer.chrome.com/docs/devtools/network/reference#copy)。リクエストには機密の値が入りうるものとして扱い、コピーしたコマンドを学習ログ・チャット・コミットにそのまま貼らないでください。
- Copy as cURL のコマンドが、Windows のどのシェル（cmd、PowerShell、Git Bash）向けの引用符で書かれるかは、ドキュメントに書かれていません（【未確認】）。PowerShell で使うなら Copy as PowerShell を選びます。cURL のコマンドを PowerShell で打つときは、`curl` が別名になっているシェルがあるので、`curl.exe` と書きます（11/22 の資料4節）。

### 確認問題

1. 画面で「取り消す」を押すと 403 になります。Copy as cURL で取り出したコマンドを `curl.exe` で送ると 204 が返りました。次に何を疑いますか。

### 解答

1. ブラウザから送ったときにだけ起きているので、ブラウザの条件の違いを疑います。Headers タブで、ブラウザのリクエストにだけある（または、ないものがある）ヘッダーを比べます（`Origin` と CORS の設定は 11/18 午前の資料4節）。コピーしたコマンドに入るヘッダーは上のとおり【未確認】なので、何が入っていたかも Headers タブと照らし合わせます。

---

## 5. Console と合わせて見る

Network パネルは通信だけを記録します。JS の例外や Vue の警告は Console に出ます。

| Console に出るもの | 条件・注意 | 根拠 |
|---|---|---|
| ブラウザが記録する通信のメッセージ（404 など） | 既定で出る。Console Settings の Hide network で消せる | [一次情報：Console features reference「Hide network messages」](https://developer.chrome.com/docs/devtools/console/reference#network) |
| CORS のエラー | 設定 Show CORS errors in the console で出し分けられる。エラーの横のボタンから、Network パネルの該当リクエストへ移れる | [一次情報：同「Show or hide CORS errors」](https://developer.chrome.com/docs/devtools/console/reference#cors-errors) |
| `[Vue warn]: …` | Vue の開発用ビルドのときだけ `console.error` で出る。本番用ビルドでは出ない | [ソース：vue v2.6.12 src/core/util/debug.js L11-26](https://github.com/vuejs/vue/blob/v2.6.12/src/core/util/debug.js#L11-L26) |
| フックやイベントハンドラで起きた例外 | `console.error` で出る。ただし、`Vue.config.errorHandler` が例外を投げずに戻ったときや、親の `errorCaptured` が `false` を返したときは出ない | [ソース：vue v2.6.12 src/core/util/error.js L9-34](https://github.com/vuejs/vue/blob/v2.6.12/src/core/util/error.js#L9-L34)、[同 L58-83](https://github.com/vuejs/vue/blob/v2.6.12/src/core/util/error.js#L58-L83) |

- エラーだけを見たいときは、Log Levels で Error 以外を外します [一次情報：Console features reference「Filter by log level」](https://developer.chrome.com/docs/devtools/console/reference#level)。
- Console も既定ではページを読み込むたびに消えるので、Console Settings の Preserve Log を入れておきます [一次情報：同「Persist messages across page loads」](https://developer.chrome.com/docs/devtools/console/reference#persist)。
- 11/28 の例の画面のように、API のエラーを画面のコードが `catch` している場合、JS の例外は起きません。Console に何も出ていなくても、Network パネルの Status 列を見てください。

現場の画面が開発用ビルドで動いているか（`[Vue warn]` が出るか）と、`Vue.config.errorHandler` を設定しているかは【未確認】です。

---

## 実測した環境

この資料では実測をしていません。手元の Chrome の版だけを確かめました。

| 項目 | 内容 |
|---|---|
| ブラウザ | Google Chrome 158.0.8127.37（Windows 11。レジストリの `HKCU\Software\Google\Chrome\BLBeacon` の `version`） |
| 参照した実測 | 11/17 午前（400 の本文が Tomcat の HTML になる）、11/26（ブレークポイントで止めている間は応答が返らない）、11/28（画面の操作ごとの API の呼び出し順） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| Chrome 158 での、メニューの名前と位置（Preserve log、Disable cache、Copy as …、Method 列の足し方など） | ドキュメントの最終更新日が手元の版より前で、Claude Code は DevTools の画面を操作できない | 今日の演習で、この資料の1・2・4節のとおりに操作してみる |
| Copy as cURL のコマンドに Cookie・認証のヘッダーが入るか、どのシェル向けの書き方になるか | ドキュメントに書かれていない | コピーしたものを、貼る前に自分で読む。Headers タブと照らし合わせる |
| 現場の画面で、Initiator がどのファイルを指すか | 現場のビルドを見ていない | 参画後に Initiator のリンクを開いてみる |
| 現場の動作確認で使うブラウザ | 現場に聞いていない | 参画後に確かめる |
| 現場の画面が開発用ビルドか、`Vue.config.errorHandler` を設定しているか | 現場のコードを見ていない | 参画後に、画面の起動処理（`new Vue(...)` の前後）を見る |
| フロントとバックエンドのオリジンが同じか（CORS が関係するか）、API の仕様書の場所 | 現場の構成を見ていない | 参画後に確かめる |

## 参照した一次情報

- Inspect network activity：https://developer.chrome.com/docs/devtools/network
- Network features reference：https://developer.chrome.com/docs/devtools/network/reference
- Open Chrome DevTools：https://developer.chrome.com/docs/devtools/open
- Console overview：https://developer.chrome.com/docs/devtools/console
- Console features reference：https://developer.chrome.com/docs/devtools/console/reference
- vue 2.6.12 のソース：`src/core/util/debug.js`、`src/core/util/error.js`（GitHub の `vuejs/vue`、`v2.6.12` タグ）
