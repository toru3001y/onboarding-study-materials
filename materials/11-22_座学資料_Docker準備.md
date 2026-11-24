# 11/22（日） 座学資料：Docker の準備（postgres・tomcat）

演習に入る前に読む資料です。この資料で確かめるのは次の3点です。

- `postgres:14.2` の起動に**必要な環境変数**と、その環境変数が**いつ効いて、いつ効かないか**
- `tomcat:9.0-jdk17-temurin` で、**WAR をどこに置くと、どの URL で動くか**
- 2つのコンテナを**起動・停止・作り直す**とき、**何が残って何が消えるか**

11/16・11/17・11/18 の verify では、Claude Code が作った `study-postgres`・`study-tomcat` を使ってきました。今日は、同じことを自分の手で一からできるようにして、11/30 の環境構築手順にそのまま使えるメモを作ります。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 1 | `postgres:14.2`：環境変数・データの置き場所・接続 | 7分 |
| 2 | `tomcat:9.0-jdk17-temurin`：WAR の置き場所と URL | 7分 |
| 3 | 起動・停止・作り直しの手順（11/30 用のメモ） | 12分 |
| 4 | Windows ＋ Docker Desktop で詰まりやすい点 | 4分 |

- 1・2・4節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。3節は手順そのものです。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：Hub postgres L…]`・`[一次情報：Hub tomcat L…]`：Docker Hub の [postgres](https://hub.docker.com/_/postgres)・[tomcat](https://hub.docker.com/_/tomcat) のページの説明です。この説明の元の文章は GitHub の docker-library/docs にあります。行番号は、2026-11-25 時点のコミット（`218b235`）の `postgres/content.md`・`tomcat/content.md` の行です。Hub の postgres の説明は 25000 字で切られています。今日引用する箇所は、1節の「Caveats」を除いて Hub のページにも入っていることを確かめています（「Caveats」は GitHub の文章だけにあります）
  - `[一次情報：docker … リファレンス]`：Docker のドキュメント（docs.docker.com）の CLI リファレンスとストレージの説明です
  - `[一次情報：Tomcat 9 …]`：Tomcat 9.0 のドキュメントです。`[ソース：Tomcat 9.0.124 …]` は、GitHub の `9.0.124` タグのソースです
  - `[実測：verify/11-22/docker-setup …]`：PowerShell 7 から実際にコンテナを動かした結果です。ログ（`log/postgres.log` などの番号付きの手順）からコピーしています
- コマンドは **PowerShell 7** で書いています。実測もすべて PowerShell 7.6.10 で行いました。Git Bash で打つときの違いは4節にあります。
- 実測では、いまある `study-postgres`・`study-tomcat` を壊さないように、別の名前のコンテナ（`study-postgres-check`・`study-tomcat-check`）とポート（55433・18080）を使いました。3節の手順は、名前とポートを `study-postgres`・`study-tomcat` 用に置き換えて書いています。

### 今日の課題・完了条件との対応

| スケジュールの読む・課題・完了条件 | この資料の節 |
|---|---|
| Docker Hub の postgres・tomcat の説明を読む（環境変数、WAR の置き場所） | 1、2 |
| `postgres:14.2` を起動し、psql で接続できることを確かめる | 1、3.2 |
| `tomcat:9.0-jdk17-temurin` を起動し、申請管理アプリの WAR を置いて `/hello` が返ることを確かめる | 2、3.3 |
| 2つのコンテナを起動・停止・作り直す手順をメモにしてある | 3（そのまま 11/30 のメモに使う） |

---

## 1. `postgres:14.2`：環境変数・データの置き場所・接続

### 何のための仕組みか

`postgres` イメージは、最初に起動したときに `initdb` でデータベースを作ります。そのときに、スーパーユーザーのパスワードや最初のデータベースの名前を、環境変数で渡します。

> The only variable required is `POSTGRES_PASSWORD`, the rest are optional.
> [一次情報：Hub postgres L49](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L49)

### 構文とルール

**環境変数（今日使うもの）**

| 環境変数 | 必須か | 意味 | 根拠 |
|---|---|---|---|
| `POSTGRES_PASSWORD` | 必須（空も不可） | スーパーユーザーのパスワード | [一次情報：Hub postgres L55](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L55) |
| `POSTGRES_USER` | 任意 | スーパーユーザーの名前。省略すると `postgres` | [一次情報：Hub postgres L63](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L63) |
| `POSTGRES_DB` | 任意 | 最初に作るデータベースの名前。省略すると `POSTGRES_USER` と同じ名前 | [一次情報：Hub postgres L69](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L69) |

これまでの verify と同じく、`POSTGRES_DB=study` にして、ユーザーは `postgres` のままにします。

**環境変数が効くのは、データの置き場所が空のときだけ**

> **Warning**: the Docker specific variables will only have an effect if you start the container with a data directory that is empty; any pre-existing database will be left untouched on container startup.
> [一次情報：Hub postgres L51](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L51)

実測では、データを残したまま作り直して、別の `POSTGRES_PASSWORD` を渡しました。初期化は飛ばされ（`PostgreSQL Database directory appears to contain a database; Skipping initialization`）、**新しく渡したパスワードでは入れず、最初のパスワードで入れました** [実測：verify/11-22/docker-setup log/postgres.log 13〜17]。

**データの置き場所（ボリューム）**

`postgres:14.2` のデータは `/var/lib/postgresql/data` に置かれます（イメージの `PGDATA=/var/lib/postgresql/data`、`VOLUME` も同じ場所）[実測：verify/11-22/docker-setup log/inspect.log 1]。PostgreSQL 17 以下では、この場所にボリュームを付けるように書かれています。付けないと、作り直したときに引き継がれない匿名ボリュームができます。

> **Important Note:** (for PostgreSQL 17 and below) Mount the data volume at `/var/lib/postgresql/data` and not at `/var/lib/postgresql` (…) if no data volume is mounted at that path then the container runtime will automatically create an anonymous volume that is not reused across container re-creations.
> [一次情報：Hub postgres L103](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L103)

- **名前付きボリューム**（`-v study-postgres-data:/var/lib/postgresql/data`）にすると、コンテナを消して作り直しても、同じ名前を指定すれば同じデータが使えます。実測では、`docker run` の `-v` に存在しないボリューム名を書くと、その名前でボリュームが作られました [実測：verify/11-22/docker-setup log/postgres.log 1・12〜15]。
- **匿名ボリューム**は、コンテナを消しても残りますが、新しく作ったコンテナには自動では引き継がれません [一次情報：docker ストレージ「Named and anonymous volumes」](https://docs.docker.com/engine/storage/volumes/#named-and-anonymous-volumes)。

**接続のしかたと、パスワードが確かめられる接続**

| 接続のしかた | 認証 | 実測 |
|---|---|---|
| コンテナの中で `psql -U postgres`（`-h` なし。Unix ソケット） | `trust`（パスワード不要） | 入れた（3） |
| コンテナの中で `psql -h 127.0.0.1` | `trust` | **間違ったパスワードでも入れた**（5） |
| ホストから `127.0.0.1:<公開したポート>` | `scram-sha-256` | 正しいパスワードだけ入れた（8・9） |

[実測：verify/11-22/docker-setup log/postgres.log 3〜9]

コンテナの中の接続が `trust` になるのは、イメージの説明どおりです [一次情報：Hub postgres L57](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L57)。コンテナの外からの接続は、PostgreSQL 14 以降では `scram-sha-256` です [一次情報：Hub postgres L83](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L83)。実測の `pg_hba.conf` も、`127.0.0.1/32` などが `trust`、最後の行が `host all all all scram-sha-256` でした [実測：verify/11-22/docker-setup log/postgres.log 6]。

### 間違えやすい点

- **「`docker exec ... psql` で入れたから、パスワードは正しい」とは言えない。** コンテナの中からの接続は `-h 127.0.0.1` を付けても `trust` です。アプリ（JDBC）と同じ条件でパスワードを確かめるなら、ホストから公開したポートに接続します。
- **パスワードを変えたくて `POSTGRES_PASSWORD` だけ変えて作り直しても、効かない。** 初期化のやり直しが必要です（3.2 の「初期化からやり直す」）。
- **`docker run` に `-v` を書き忘れると、匿名ボリュームになる。** 11/16 に作った `study-postgres` がこの状態です（ボリュームの名前がランダムな文字列）[実測：verify/11-22/docker-setup log/inspect.log 3]。verify のテーブルはテストのたびに作り直すので今は困りませんが、11/30 の手順では名前付きボリュームにします。
- **初期化の途中は、TCP で接続できない。** 初回の起動では、初期化用のサーバーが Unix ソケットだけで待ち受け、そのあと本来のサーバーが `0.0.0.0` で待ち受けました [実測：verify/11-22/docker-setup log/postgres.log 2]。説明にも、初期化中は接続を受け付けないとあります [一次情報：docker-library/docs postgres/content.md L235「Caveats」](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L235)。待つときは `pg_isready -h 127.0.0.1` で TCP の待ち受けを確かめます（3.2）。

### 確認問題

**Q1-1.** `study-postgres` を `docker rm` で消し、同じ名前付きボリュームを付けて、`POSTGRES_DB=permit` に変えて作り直しました。`permit` というデータベースはできますか。

**Q1-2.** 次のうち、`POSTGRES_PASSWORD` に渡したパスワードが正しいかを確かめられるのはどれですか。
(a) `docker exec study-postgres psql -U postgres -d study -c "select 1"`
(b) `docker exec -e PGPASSWORD=... study-postgres psql -h 127.0.0.1 -U postgres -d study -c "select 1"`
(c) ホストの `psql` で `-h 127.0.0.1 -p 55432` に接続する

### 解答

**A1-1.** できません。ボリュームに前のデータが残っているので、初期化が飛ばされ、`POSTGRES_*` の環境変数は効きません [一次情報：Hub postgres L51](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/postgres/content.md#L51)。実測でも、作り直したときに渡したパスワードは効きませんでした [実測：verify/11-22/docker-setup log/postgres.log 14〜17]。データベースは、ボリュームも消して初期化からやり直すか、`create database` で作ります。

**A1-2.** (c) だけです。(a) は Unix ソケット、(b) はコンテナの中の 127.0.0.1 なので、どちらも `trust` で、パスワードを見ていません。(b) は間違ったパスワードでも入れました [実測：verify/11-22/docker-setup log/postgres.log 5・9]。

---

## 2. `tomcat:9.0-jdk17-temurin`：WAR の置き場所と URL

### 何のための仕組みか

Tomcat は、決まったフォルダ（Host の `appBase`）に置かれた WAR を見つけて、自動で配備します。`appBase` の既定は `webapps` で、`$CATALINA_BASE` からの相対パスです [一次情報：Tomcat 9 Host「appBase」](https://tomcat.apache.org/tomcat-9.0-doc/config/host.html)。このイメージの `CATALINA_BASE` は `/usr/local/tomcat` なので [一次情報：Hub tomcat L27-33](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/content.md#L27-L33)、WAR の置き場所は **`/usr/local/tomcat/webapps/`** です。

### 構文とルール

**`webapps` は最初は空**

このイメージは、Tomcat に付いてくる見本のアプリ（`ROOT`・`manager` など）を、セキュリティのために `webapps` に置いていません。見本は `webapps.dist` にあります [一次情報：Hub tomcat L11](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/content.md#L11)。そのため、起動しただけでは `/` が 404 になります [一次情報：Hub tomcat L25](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/content.md#L25)。実測でも `webapps` は空で、`/` も `/permit-app/hello` も 404 でした [実測：verify/11-22/docker-setup log/tomcat.log 3・4]。

**WAR のファイル名が URL の先頭になる**

自動配備では、アプリの URL の先頭のパス（コンテキストパス）は、ファイル名から決まります [一次情報：Tomcat 9 Context「Naming」](https://tomcat.apache.org/tomcat-9.0-doc/config/context.html#Naming)。

| 置くファイル | URL の先頭 |
|---|---|
| `permit-app.war` | `/permit-app` |
| `foo#bar.war` | `/foo/bar` |
| `ROOT.war` | `/`（空のパス） |

申請管理アプリの WAR は `permit-app.war` なので（11/12 の `pom.xml` の `<finalName>`）、`/hello` は **`http://127.0.0.1:<公開したポート>/permit-app/hello`** になります。実測では、`docker cp` で置いてから10秒ほどで配備が始まり、`200`・本文 `hello` が返りました [実測：verify/11-22/docker-setup log/tomcat.log 5〜7]。

**置いた WAR に Tomcat が気づくまで**

Host の `autoDeploy`（既定 `true`）は、動いている間に `appBase` を定期的に見て、新しい WAR を配備し、更新された WAR を再配備します [一次情報：Tomcat 9 Host「autoDeploy」](https://tomcat.apache.org/tomcat-9.0-doc/config/host.html)。この「定期的」の間隔は、Engine の `backgroundProcessorDelay`（既定 10 秒）です [一次情報：Tomcat 9 Engine「backgroundProcessorDelay」](https://tomcat.apache.org/tomcat-9.0-doc/config/engine.html)。

「更新された」かどうかは、ファイルの**更新日時**で判断しています [ソース：Tomcat 9.0.124 HostConfig.java L1318-1319](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/startup/HostConfig.java#L1318-L1319)。

**ログ**

イメージの起動コマンドは `catalina.sh run` で [一次情報：Hub tomcat L13](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/content.md#L13)、[実測：verify/11-22/docker-setup log/inspect.log 2]、Tomcat のログは `docker logs` で見られます。Tomcat と JVM の版、WAR の配備は次のように出ました [実測：verify/11-22/docker-setup log/tomcat.log 7]。

```text
... VersionLoggerListener.log Server version name:   Apache Tomcat/9.0.124
... VersionLoggerListener.log JVM Version:           17.0.21.1+2
... HostConfig.deployWAR Deploying web application archive [/usr/local/tomcat/webapps/permit-app.war]
... HostConfig.deployWAR Deployment of web application archive [/usr/local/tomcat/webapps/permit-app.war] has finished in [1,362] ms
```

`ServletContext#log` の出力は、コンテナの中の `/usr/local/tomcat/logs/localhost.<日付>.log` に出ました（11/13 の `verify/11-13/context-hierarchy` の README）。

### 間違えやすい点

- **`http://127.0.0.1:8080/hello` を開いて 404 になる。** WAR の中のアプリは `/permit-app` の下にあります。`/hello` を直下で動かしたいなら、ファイル名を `ROOT.war` にします。
- **タグ `9.0-jdk17-temurin` は、Tomcat のパッチ版を固定しない。** いまは `9.0.124-jdk17-temurin` と同じイメージを指す別名です [一次情報：docker-library/docs tomcat/README.md L135](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/README.md#L135)。いつ `pull` したかで中身が違いうるので、使った版はログの `Server version name` で記録しておきます。現場の Tomcat のパッチ版は分かっていません【未確認】。
- **11/13〜11/18 の verify は、別の置き方をしている。** WAR を `/opt/wars/` に置き、`conf/Catalina/localhost/<名前>.xml` の `docBase` でその WAR を指していました（`verify/11-13/context-hierarchy` の README）。1つの WAR を、設定を変えて複数の URL で動かすための置き方です。今日の手順では `webapps` に直接置きます。

### 確認問題

**Q2-1.** `permit-app.war` を `webapps/app.war` という名前で置きました。`/hello` を呼ぶ URL は何ですか。

**Q2-2.** 起動したばかりのコンテナで `http://127.0.0.1:8080/` が 404 になりました。Tomcat は壊れていますか。

### 解答

**A2-1.** `http://127.0.0.1:<公開したポート>/app/hello` です。コンテキストパスは、置いたファイルの名前（拡張子を除く）から決まります [一次情報：Tomcat 9 Context「Naming」](https://tomcat.apache.org/tomcat-9.0-doc/config/context.html#Naming)。WAR の中身や `pom.xml` の `artifactId` では決まりません。

**A2-2.** 壊れていません。`webapps` が空なので、`/` に対応するアプリがないだけです [一次情報：Hub tomcat L25](https://github.com/docker-library/docs/blob/218b235c1acf0d4714307f0e5ba63288c734206f/tomcat/content.md#L25)。`docker logs` に `Server startup in [...] milliseconds` が出ていれば、Tomcat は起動しています [実測：verify/11-22/docker-setup log/tomcat.log 7]。

---

## 3. 起動・停止・作り直しの手順（11/30 用のメモ）

### 3.1 何が残って何が消えるか

先に、操作ごとに何が残るかをまとめます。手順はこの表のとおりに組み立てています。

| 操作 | postgres のデータ（名前付きボリューム） | tomcat に `docker cp` で置いた WAR |
|---|---|---|
| `docker stop` → `docker start` | 残る（10・11） | 残る（9・10） |
| `docker rm` → `docker run`（作り直し） | 残る。環境変数は効かない（12〜17） | **消える**（11・12） |
| `docker rm` ＋ `docker volume rm` → `docker run` | 消えて、初期化からやり直し | ― |

[実測：verify/11-22/docker-setup log/postgres.log・log/tomcat.log の番号]

- `docker stop` は、コンテナの主プロセスに SIGTERM を送り、猶予時間のあとで SIGKILL を送ります [一次情報：docker container stop リファレンス](https://docs.docker.com/reference/cli/docker/container/stop/)。停止後の状態は、postgres が `Exited (0)`、tomcat が `Exited (143)` でした [実測：verify/11-22/docker-setup log/postgres.log 10・log/tomcat.log 9]。
- `docker rm` は、`-v` を付けると匿名ボリュームも消します [一次情報：docker container rm リファレンス](https://docs.docker.com/reference/cli/docker/container/rm/)。名前付きボリュームは `docker volume rm` で消します。コンテナが使っている間は消せません [一次情報：docker volume rm リファレンス](https://docs.docker.com/reference/cli/docker/volume/rm/)。

### 3.2 PostgreSQL（`study-postgres`）

**前提**：Docker Desktop が起動していること。`docker version` で `Server` の版が表示されれば使えます [実測：verify/11-22/docker-setup log/inspect.log 6]。Docker Desktop を GUI から起動する操作は、Claude Code では確かめていません【未確認】。

**パスワードを用意する（最初に1回）**

パスワードはリポジトリの外のファイルに置き、コマンドには環境変数で渡します（指示書 1.4）。11/16 から `~/claude-backup/study-postgres.pw` を使っています。新しく作るときは次のようにします（実測では `study-postgres-check.pw` で同じことをしました）。

```powershell
$pwFile = Join-Path $HOME 'claude-backup\study-postgres.pw'
$bytes = New-Object byte[] 24
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[System.IO.File]::WriteAllText($pwFile, ([BitConverter]::ToString($bytes) -replace '-','').ToLower())
```

`RandomNumberGenerator.Fill` は PowerShell 7 で動かしました。Windows PowerShell 5.1 では試していません【未確認】。

**作る（初回、または作り直し）**

```powershell
$env:STUDY_PG_PASSWORD = (Get-Content (Join-Path $HOME 'claude-backup\study-postgres.pw') -Raw).Trim()
docker run -d --name study-postgres `
  -e POSTGRES_PASSWORD=$env:STUDY_PG_PASSWORD -e POSTGRES_DB=study `
  -p 127.0.0.1:55432:5432 `
  -v study-postgres-data:/var/lib/postgresql/data `
  postgres:14.2
```

| オプション | 意味 |
|---|---|
| `-d` | バックグラウンドで動かし、コンテナ ID を表示する [一次情報：docker container run リファレンス](https://docs.docker.com/reference/cli/docker/container/run/) |
| `--name study-postgres` | コンテナの名前（指示書 3.4 で `study-` から始める） |
| `-e` | 環境変数（1節） |
| `-p 127.0.0.1:55432:5432` | ホストの `127.0.0.1` の 55432 を、コンテナの 5432 につなぐ。IP を省くと全部のネットワークの口（`0.0.0.0`）に公開され、外から届く [一次情報：docker container run「Publish or expose port」](https://docs.docker.com/reference/cli/docker/container/run/#publish) |
| `-v study-postgres-data:/var/lib/postgresql/data` | 名前付きボリューム（1節） |

ポートを 5432 でなく 55432 にしているのは、このPCの 5432 をホストの PostgreSQL 17 が使っているためです [実測：verify/11-22/docker-setup log/windows-shell.log 5]。

**起動を待つ・接続する**

```powershell
# TCP で待ち受けるまで待つ（初期化の途中は Unix ソケットだけなので、-h 127.0.0.1 を付ける）
do { Start-Sleep 1; docker exec study-postgres pg_isready -h 127.0.0.1 -U postgres } until ($LASTEXITCODE -eq 0)

# コンテナの中の psql（パスワードは見られない。1節）
docker exec -it study-postgres psql -U postgres -d study

# ホストの psql から、パスワードを確かめて接続する（PostgreSQL 17 付属の psql の例）
$env:PGPASSWORD = $env:STUDY_PG_PASSWORD
& 'C:\Program Files\PostgreSQL\17\bin\psql.exe' -h 127.0.0.1 -p 55432 -U postgres -d study -c "select version()"
Remove-Item Env:PGPASSWORD
```

- `-it` は、標準入力を開いたままにして（`-i`）、端末を割り当てる（`-t`）指定で、`psql` を対話で使うときに付けます [一次情報：docker container exec リファレンス](https://docs.docker.com/reference/cli/docker/container/exec/)。実測は `-c` で1文ずつ流しました。
- 待つループは、いまの `study-postgres` を `docker start` した直後に、この形のまま動かしました [実測：verify/11-22/docker-setup log/inspect.log 5]。
- `select version()` が `PostgreSQL 14.2 (Debian 14.2-1.pgdg110+1) ...` を返せば完了です [実測：verify/11-22/docker-setup log/postgres.log 8]。

**停止・再開**

```powershell
docker stop study-postgres
docker start study-postgres
```

**作り直し（データを残す）**：上の「作る」と同じコマンドをもう一度使います。

```powershell
docker stop study-postgres
docker rm study-postgres
# → 「作る」の docker run をもう一度（ボリューム名を同じにする）
```

**初期化からやり直す（データを消す。パスワードや `POSTGRES_DB` を変えたいとき）**

```powershell
docker stop study-postgres
docker rm study-postgres
docker volume rm study-postgres-data
# → 「作る」の docker run をもう一度（このときの環境変数が効く）
```

### 3.3 Tomcat（`study-tomcat`）

**作る（初回、または作り直し）**

```powershell
docker run -d --name study-tomcat -p 127.0.0.1:8080:8080 tomcat:9.0-jdk17-temurin
```

**WAR を置く・確かめる**

```powershell
# 申請管理アプリの WAR を mvn package（JDK 17）で作ってから
docker cp C:\pleiades\2026-09\workspace\permit-app\target\permit-app.war study-tomcat:/usr/local/tomcat/webapps/permit-app.war

# 10 秒ほど待ってから
curl.exe -i http://127.0.0.1:8080/permit-app/hello
docker logs study-tomcat
```

`HTTP/1.1 200` と本文 `hello` が返れば完了です [実測：verify/11-22/docker-setup log/tomcat.log 6]。`curl` ではなく `curl.exe` と書く理由は4節にあります。

**WAR を置き直す（アプリを直したとき）**

WAR を作り直してから、同じ `docker cp` をもう一度使います。置いた WAR の更新日時が前と違えば、Tomcat がアンデプロイして配備し直します [実測：verify/11-22/docker-setup log/tomcat-redeploy.log 4]、[ソース：Tomcat 9.0.124 HostConfig.java L1360-1365](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/startup/HostConfig.java#L1360-L1365)。更新日時が同じだと配備し直しません（Q3-2）。再配備されないときは、`docker logs study-tomcat` に `Undeploying context` が出たかと、置いた WAR の更新日時を確かめます。

```powershell
docker exec study-tomcat stat -c '%y' /usr/local/tomcat/webapps/permit-app.war
```

**停止・再開**

```powershell
docker stop study-tomcat
docker start study-tomcat     # 置いた WAR は残っている
```

**作り直し**

```powershell
docker stop study-tomcat
docker rm study-tomcat
# → 「作る」の docker run をもう一度 → WAR は消えているので、「WAR を置く」からやり直す
```

**作り直しても WAR を残したいとき（バインドマウント）**

ホストのフォルダを `webapps` に重ねると、WAR はホストのフォルダに置かれるので、作り直しても残ります。実測では、作り直したあと `docker cp` なしで `200` が返りました [実測：verify/11-22/docker-setup log/tomcat.log 13〜15]。

```powershell
# <ホストのフォルダ> に permit-app.war をコピーしておく
docker run -d --name study-tomcat -p 127.0.0.1:8080:8080 `
  -v "<ホストのフォルダ>:/usr/local/tomcat/webapps" tomcat:9.0-jdk17-temurin
```

ただし、次の2点に気をつけます。

- Tomcat が展開したフォルダ（`permit-app`）も、ホストのフォルダにできます [実測：verify/11-22/docker-setup log/tomcat.log 14]。
- 実測では、作り直したあとの配備に 18,076 ms かかりました。`docker cp` で置いたときは 1,362 ms でした [実測：verify/11-22/docker-setup log/tomcat.log 7・16]。1回ずつの計測なので、いつもこの差が出るかは確かめていません。

### 3.4 11/30 の前にすること（いまの `study-postgres`・`study-tomcat`）

いまある2つのコンテナは、3.2・3.3 の手順と次の点が違います [実測：verify/11-22/docker-setup log/inspect.log 3・4]。

| コンテナ | 違い |
|---|---|
| `study-postgres` | データが**匿名ボリューム**にある（`-v` なしで作った） |
| `study-tomcat` | ポートを `8080:8080`（IP なし）で公開している。つまり `0.0.0.0` |

3.2・3.3 の形に作り直すかどうかは、11/30 の環境構築で決めます。作り直す場合、`study-postgres` の匿名ボリュームのデータは新しいコンテナに引き継がれません（1節）。今の verify のテーブルは、テストを動かすたびに作り直すので、データが引き継がれなくても困りません。

### 確認問題

**Q3-1.** `study-tomcat` を `docker rm` して作り直したら、`/permit-app/hello` が 404 になりました。原因と直し方を答えてください。

**Q3-2.** `permit-app.war` を直さずに、同じファイルをもう一度 `docker cp` しました。Tomcat は配備し直しますか。

### 解答

**A3-1.** `docker cp` で置いた WAR はコンテナの中にあるので、コンテナを消すと一緒に消えます [実測：verify/11-22/docker-setup log/tomcat.log 11・12]。もう一度 `docker cp` で置くか、バインドマウントにします。

**A3-2.** しません。`docker cp` は元のファイルの更新日時を保ちました。そのため、Tomcat から見ると WAR は更新されていません [実測：verify/11-22/docker-setup log/tomcat-redeploy.log 2・3]。Tomcat は更新日時が変わったかどうかで判断しています [ソース：Tomcat 9.0.124 HostConfig.java L1318-1319](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/startup/HostConfig.java#L1318-L1319)。`docker cp` のリファレンスには「Unix の `cp -a` のように振る舞う」とありますが、更新日時を保つとは書かれていません [一次情報：docker container cp リファレンス](https://docs.docker.com/reference/cli/docker/container/cp/)。WAR を作り直したときに更新日時が変わるか（`mvn package` が毎回 WAR を書き直すか）は確かめていません【未確認】。

---

## 4. Windows ＋ Docker Desktop で詰まりやすい点

### 何のための節か

Docker のコマンドは同じでも、打つシェルによって結果が変わることがあります。今日の実測で出たものだけを挙げます。

### 構文とルール

**Git Bash では、コンテナの中のパスが Windows のパスに書き換えられる**

```text
$ docker exec study-tomcat-check ls /usr/local/tomcat/webapps
ls: cannot access 'C:/Program Files/Git/usr/local/tomcat/webapps': No such file or directory
```

前に `MSYS_NO_PATHCONV=1` を付けると、書き換えられずに通りました [実測：verify/11-22/docker-setup log/windows-shell.log 1・2]。11/13 の verify でも同じ理由で付けています。今日の PowerShell での実測では、コンテナの中のパスはそのまま渡りました [実測：verify/11-22/docker-setup log/tomcat.log 3]。

**Windows PowerShell 5.1 の `curl` は curl ではない**

| シェル | `curl` が指すもの |
|---|---|
| Windows PowerShell 5.1 | `Invoke-WebRequest` の別名 |
| PowerShell 7.6.10 | `C:\WINDOWS\system32\curl.exe` |

[実測：verify/11-22/docker-setup log/windows-shell.log 4]

どちらのシェルで打っても同じになるように、この資料では `curl.exe` と書いています。

**ポートがすでに使われている**

`-p` で公開しようとしたポートを、ホストのほかのプログラムが使っていることがあります。このPCでは 5432 をホストの PostgreSQL 17 が使っていました [実測：verify/11-22/docker-setup log/windows-shell.log 5]。使っているプロセスは次で調べられます。

```powershell
Get-NetTCPConnection -State Listen | Where-Object LocalPort -in 5432,8080 |
  ForEach-Object { "$($_.LocalAddress):$($_.LocalPort) $((Get-Process -Id $_.OwningProcess).ProcessName)" }
```

Docker のコンテナが公開しているポートは、`com.docker.backend` として出ました。

**ホストの psql のメッセージが文字化けする**

日本語の Windows でホストの `psql`（PostgreSQL 17 付属）のエラーを PowerShell からファイルに残したところ、文字化けしました。`$env:LC_MESSAGES = 'C'` にすると、メッセージが英語になって読めました [実測：verify/11-22/docker-setup README「ログの読み方の注意」]。

### 確認問題

**Q4-1.** Git Bash で `docker cp target/permit-app.war study-tomcat:/usr/local/tomcat/webapps/permit-app.war` が失敗しました。何を疑いますか。

### 解答

**A4-1.** コンテナの中のパス（`/usr/local/tomcat/...`）が、Git Bash に Windows のパスに書き換えられていないかを疑います。`MSYS_NO_PATHCONV=1` を付けて打ち直すか、PowerShell で打ちます [実測：verify/11-22/docker-setup log/windows-shell.log 1・2]。今日の実測で確かめたのは `docker exec` の引数です。`docker cp` の `コンテナ名:パス` の形が書き換えられるかは確かめていません【未確認】。11/13 の verify では、`docker cp` の前に `MSYS_NO_PATHCONV=1` を設定していました。

---

## 実測した環境

| 項目 | 内容 |
|---|---|
| OS ／ Docker | Windows 11 Pro ／ Docker Desktop（Client・Server 29.9.3、context `desktop-linux`） |
| シェル | PowerShell 7.6.10（比較に Windows PowerShell 5.1、Git Bash 5.2.37） |
| `postgres:14.2` | 2022-05-11 作成のイメージ（11/16 と同じ）。`PostgreSQL 14.2 (Debian 14.2-1.pgdg110+1)` |
| `tomcat:9.0-jdk17-temurin` | 2026-11-20 作成のイメージ（`tomcat@sha256:3a78549294409e66975d1a02507be2dc42561877d52f8dbe62f0fca196d199d6`）。Apache Tomcat/9.0.124、JVM 17.0.21.1+2 |
| WAR | 申請管理アプリ（`permit-app`）の `target/permit-app.war`（11/13 にビルドしたもの） |
| verify プロジェクト | `verify/11-22/docker-setup`（Maven ではない。ログと README だけ） |

## 【未確認】の一覧

| 項目 | 理由 | 確かめ方 |
|---|---|---|
| Docker Desktop を GUI から起動する操作、起動していないときのエラー | GUI の操作は Claude Code で確かめられない。動いているほかのコンテナを止めないよう、Docker Desktop は止めていない | 手元で Docker Desktop を終了して `docker version` を打つ |
| `RandomNumberGenerator.Fill` が Windows PowerShell 5.1 で動くか | PowerShell 7 でだけ実行した | Windows PowerShell 5.1 で 3.2 のパスワード作成を打つ |
| Git Bash で `docker cp` の `コンテナ名:パス` が書き換えられるか | 確かめたのは `docker exec` の引数だけ | Git Bash で `MSYS_NO_PATHCONV` なしの `docker cp` を打つ |
| 現場の Tomcat のパッチ版 | 現場の情報がない | 現場の Tomcat の起動ログの `Server version name` を見る |
| バインドマウントのときの配備の遅さが、いつも出るか | 1回ずつの計測 | 同じ手順を何回か繰り返して、`has finished in` の時間を比べる |
| `mvn package` し直したとき、WAR の更新日時が変わるか | `permit-app` ではビルドしていない（読むだけ） | `mvn package` の前後で `target/permit-app.war` の更新日時を比べる |

## 参照した一次情報

- Docker Hub：
  - postgres：https://hub.docker.com/_/postgres
  - tomcat：https://hub.docker.com/_/tomcat
  - 説明の元の文章（docker-library/docs、コミット `218b235c1acf0d4714307f0e5ba63288c734206f`）：`postgres/content.md`、`tomcat/content.md`、`tomcat/README.md`
- Docker ドキュメント：
  - CLI リファレンス：`docker container run`・`exec`・`stop`・`rm`・`cp`、`docker volume rm`（https://docs.docker.com/reference/cli/docker/ 以下）
  - ストレージ「Volumes」：https://docs.docker.com/engine/storage/volumes/
- Tomcat 9.0 ドキュメント：
  - Host（`appBase`・`autoDeploy`）：https://tomcat.apache.org/tomcat-9.0-doc/config/host.html
  - Context（Naming）：https://tomcat.apache.org/tomcat-9.0-doc/config/context.html
  - Engine（`backgroundProcessorDelay`）：https://tomcat.apache.org/tomcat-9.0-doc/config/engine.html
- Tomcat 9.0.124 のソース（GitHub の `9.0.124` タグ）：`java/org/apache/catalina/startup/HostConfig.java`
