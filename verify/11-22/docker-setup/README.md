# verify/11-22/docker-setup

11/22 の座学資料（[11-22_座学資料_Docker準備.md](../../../materials/11-22_座学資料_Docker準備.md)）で使った実測です。Windows の PowerShell 7 から、Docker Desktop の `postgres:14.2` と `tomcat:9.0-jdk17-temurin` を起動・停止・作り直しして、次のことを確かめました。

- `postgres:14.2`：`psql` で接続できること。パスワードが確かめられるのはどの接続か。作り直したとき、名前付きボリュームのデータと `POSTGRES_PASSWORD` がどうなるか
- `tomcat:9.0-jdk17-temurin`：`webapps` が空であること。申請管理アプリ（`permit-app`）の WAR を置くと `/permit-app/hello` が `hello` を返すこと。停止・作り直しで WAR がどうなるか。WAR を置き直したときに再配備されるか
- Windows のシェルで詰まりやすい点（Git Bash のパス変換、Windows PowerShell 5.1 の `curl`、使用中のポート）

このプロジェクトは Maven のプロジェクトではありません（`pom.xml` がない）。そのため、ほかの verify と違って `mvn test` の対象になりません。ログは、コマンドと出力をそのまま残したものです。

## 使ったコンテナ・ボリューム（実測のあとに削除済み）

11/16 以降の verify で使っている `study-postgres`・`study-tomcat` には触らず、実測用に次の3つを作って、最後に削除しました（`log/cleanup.log`）。

| 名前 | 種類 | 公開したポート |
| --- | --- | --- |
| `study-postgres-check` | コンテナ（`postgres:14.2`） | `127.0.0.1:55433` → 5432 |
| `study-postgres-check-data` | 名前付きボリューム（`/var/lib/postgresql/data`） | ― |
| `study-tomcat-check` | コンテナ（`tomcat:9.0-jdk17-temurin`） | `127.0.0.1:18080` → 8080 |

`study-postgres`（55432）・`study-tomcat`（8080）とぶつからないように、ポートを変えています。ホストの 5432 は、ホストに入っている PostgreSQL 17 が使っていました（`log/windows-shell.log` の5）。

## パスワードの扱い

- `study-postgres-check` の最初のパスワードは、ランダムに作ってリポジトリの外（`~/claude-backup/study-postgres-check.pw`）に置き、環境変数 `STUDY_PG_PASSWORD` で渡しました。ログには `$env:STUDY_PG_PASSWORD` と書いた形で残っていて、値は入っていません（`grep -F` で0件を確認）。
- ログに出てくる `changed-password`・`wrong-password` は、わざと書いたダミーの値です。「作り直しのときに渡しても効かない」「間違ったパスワードでは入れない」ことを見るためだけに使いました。

## 確かめたことと結果

### postgres（`log/postgres.log`）

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1・2 | 名前付きボリュームを付けて起動 | ボリュームは `docker run` のときに作られた。初回だけ `initdb` が走り、`PostgreSQL init process complete; ready for start up.` が出た |
| 3 | コンテナの中から `psql`（`-h` なし） | パスワードなしで入れた。`PostgreSQL 14.2 (Debian 14.2-1.pgdg110+1)` |
| 4・5 | コンテナの中から `psql -h 127.0.0.1` | **間違ったパスワードでも入れた**。コンテナの中の 127.0.0.1 は `trust`（6） |
| 6 | `pg_hba.conf` | `local`・`127.0.0.1/32`・`::1/128` が `trust`、最後に `host all all all scram-sha-256` |
| 8・9 | ホストの `psql`（PostgreSQL 17.5 に付属）から `127.0.0.1:55433` | 正しいパスワードで入れた。間違ったパスワードは `FATAL: password authentication failed`（終了コード 2） |
| 10・11 | `docker stop` → `docker start` | データは残った |
| 12〜15 | `docker rm`（`-v` なし）→ 同じボリュームで `docker run` し直す | ボリュームは残り、`Skipping initialization` が出て、データも残った |
| 16・17 | 作り直しのときに別の `POSTGRES_PASSWORD` を渡す | **新しいパスワードでは入れず、最初のパスワードで入れた** |

### tomcat（`log/tomcat.log`）

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1 | イメージの版 | `tomcat@sha256:3a78549294409e66975d1a02507be2dc42561877d52f8dbe62f0fca196d199d6`（作成 2026-11-20）。`TOMCAT_VERSION=9.0.124`、`JAVA_VERSION=jdk-17.0.21.1+2` |
| 3・4 | 起動直後の `webapps` | 空。見本のアプリは `webapps.dist` にあった。`/` も `/permit-app/hello` も 404 |
| 5〜8 | WAR を `docker cp` で `webapps/permit-app.war` に置く | 約10秒後に `HostConfig.deployWAR Deploying web application archive` が出て、配備に 1,362 ms。`/permit-app/hello` は `200`、本文 `hello` |
| 9・10 | `docker stop` → `docker start` | WAR は残り、すぐに 200 |
| 11・12 | `docker rm` → 同じコマンドで `docker run` し直す | **WAR は消えて 404** |
| 13〜16 | ホストのフォルダを `webapps` にバインドマウント | 作り直しても `docker cp` なしで 200。Tomcat が展開したフォルダ `permit-app` がホストのフォルダにできた。作り直したあとの配備は 18,076 ms で、5〜8 の 1,362 ms より長かった |

停止したあとの状態は、postgres が `Exited (0)`、tomcat が `Exited (143)` でした。

### WAR の置き直し（`log/tomcat-redeploy.log`）

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 2 | `docker cp` で置いた WAR の更新日時 | ホストの WAR と同じ（2026-11-13 04:49:03 UTC）。`docker cp` は更新日時を保った |
| 3 | **同じ WAR** をもう一度 `docker cp` | 再配備されなかった（配備のログは最初の1回だけ） |
| 4 | 中身は同じで更新日時だけ新しい WAR を `docker cp` | 約3秒後に `Undeploying context [/permit-app]` → `Deploying web application archive` が出た |

Tomcat 9.0.124 の `HostConfig#checkResources` は、記録しておいた更新日時と今の更新日時が違うかどうかで判断しています（[ソース：Tomcat 9.0.124 HostConfig.java L1318-1319](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/startup/HostConfig.java#L1318-L1319)）。XML の記述子がない WAR は、アンデプロイして配備し直します（[L1360-1365](https://github.com/apache/tomcat/blob/9.0.124/java/org/apache/catalina/startup/HostConfig.java#L1360-L1365)）。

### Windows のシェル（`log/windows-shell.log`）

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1・2 | Git Bash で `docker exec ... ls /usr/local/tomcat/webapps` | 何もしないと `C:/Program Files/Git/usr/local/tomcat/webapps` に変換されて失敗。`MSYS_NO_PATHCONV=1` を付けると成功 |
| 4 | `curl` が何を指すか | Windows PowerShell 5.1 では `Invoke-WebRequest` の別名（Alias）。PowerShell 7.6.10 では `C:\WINDOWS\system32\curl.exe` |
| 5 | 使用中のポート | 5432 はホストの `postgres` プロセス。55433・18080 は `com.docker.backend`（Docker Desktop） |

### イメージといまのコンテナの設定（`log/inspect.log`）

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1 | `postgres:14.2` のデータの置き場所 | `VOLUME` と `PGDATA` がどちらも `/var/lib/postgresql/data` |
| 2 | `tomcat:9.0-jdk17-temurin` の起動コマンド | `["catalina.sh","run"]`、作業フォルダ `/usr/local/tomcat`、8080/tcp |
| 3 | いまの `study-postgres`（11/16 に作成） | `127.0.0.1:55432` に公開。データは**匿名ボリューム**（名前がランダムな文字列） |
| 4 | いまの `study-tomcat`（11/13 に作成） | `HostIp` が空（＝ `0.0.0.0`）で 8080 に公開。ボリュームなし |
| 5 | 資料 3.2 の待ち方のループ | `docker start study-postgres` の直後に、資料と同じ形で動かした（1回目で `accepting connections`） |
| 6 | Docker が使える状態か | `docker version` で Client・Server とも 29.9.3、context `desktop-linux` |

## ログの読み方の注意

- `（/permit-app/hello が 200 を返すまで：N 秒で 200）` などの N は、1秒おきに確かめたループの回数です。1回の `curl.exe` が応答を待って止まることがあるので、実際にかかった時間ではありません。実際の時間は `docker logs` の時刻で見てください。
- `log/postgres.log` の 8・9 は、ホストの `psql` のメッセージを英語にするため `$env:LC_MESSAGES = 'C'` を設定して実行しました（日本語のメッセージが CP932 で出て、ログが文字化けしたため）。
- 13〜16 のバインドマウントには、Claude Code の作業用フォルダに WAR をコピーして使いました。ログではフォルダのパスを `<ホストのフォルダ>` と書いています。

## 環境

| 項目 | 値 |
| --- | --- |
| OS | Windows 11 Pro |
| Docker | Docker Desktop。Client・Server とも 29.9.3、context `desktop-linux` |
| シェル | PowerShell 7.6.10（実測はすべてこれ）。比較に Windows PowerShell 5.1.26100.9818、Git Bash（GNU bash 5.2.37） |
| `postgres:14.2` | イメージ ID `sha256:9dbc24674f25eb449df11179ed3717c47348fb3aa985ae14b3936d54c2c09dde`（作成 2022-05-11）、`postgres@sha256:2c954f8c5d03da58f8b82645b783b56c1135df17e650b186b296fa1bb71f9cfd`。11/16 の `study-postgres` と同じイメージ |
| `tomcat:9.0-jdk17-temurin` | イメージ ID `sha256:3b116d3bb15d43208c64fe93cadc43c8192896dd12d39d84628a250b463b91bd`（作成 2026-11-20）、`tomcat@sha256:3a78549294409e66975d1a02507be2dc42561877d52f8dbe62f0fca196d199d6`。Apache Tomcat/9.0.124、JVM 17.0.21.1+2 |
| ホストの `psql` | PostgreSQL 17.5 に付属（`C:\Program Files\PostgreSQL\17\bin\psql.exe`。PATH には入っていない） |
| WAR | `permit-app/target/permit-app.war`（6,120,197 bytes、2026-11-13 13:49 作成）。`permit-app` ではビルドしていない。ソースと `pom.xml` はすべてこの WAR より古い |
| 実行日 | 2026-11-25（ログの時刻は UTC で 2026-11-24 15:20〜15:26） |
