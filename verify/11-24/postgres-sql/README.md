# verify/11-24/postgres-sql

11/24 午前の座学資料（[11-24_午前_座学資料_PostgreSQL14.md](../../../materials/11-24_午前_座学資料_PostgreSQL14.md)）の SQL を、`study-postgres`（`postgres:14.2`）ですべて実行した記録です。

このプロジェクトは Maven ではありません（`pom.xml` がない）。そのため、ほかの verify と違って `mvn test` の対象になりません（11/22・11/28 と同じ扱い）。ログは、実行した SQL と結果を psql の `--echo-all` で並べたものです。

## 使ったデータベース

- `study-postgres` の `study` データベースに、スキーマ `verify_1124` を作りました。`public` と、11/16 の verify が使う `public.study_notice_log` には触っていません。
- 実測のあとも `verify_1124` は残しています（承認済み）。資料を読みながら、psql で同じ SQL を打って確かめるためです。最後に `00-schema.sql` を流し直して、初期データの状態に戻してあります（`log/99-reset.log`）。
- 接続は、コンテナの中の psql（Unix ソケット）です。パスワードは使っていません（11/22 の資料1節）。

## 構成

| パス | 内容 |
| --- | --- |
| `sql/00-schema.sql` | スキーマ `verify_1124` を作り直し、`reviewer`・`review_schedule`・`review_schedule_event` と初期データを入れる |
| `sql/01-join.sql` 〜 `sql/04-update.sql` | 資料の1〜4節の SQL。番号（`-- 1-3` など）は資料の実測の番号と同じ。04 はすべて `BEGIN`〜`ROLLBACK` の中 |
| `sql/05-session-a.sql`・`sql/05-session-b.sql` | 資料の5節。2つのセッションで同じ行を読む・更新する |
| `run.sh` | 上の SQL を順に流して、出力を `log/` に残す（Git Bash から実行） |
| `log/` | `environment.log`（版と設定）、`00-schema.log` 〜 `05-session-b.log`、`99-reset.log` |

## 動かし方

```
docker start study-postgres
bash verify/11-24/postgres-sql/run.sh
```

`run.sh` は、psql を次の形で呼びます。

```
docker exec -i study-postgres sh -c 'exec stdbuf -oL psql -U postgres -d study -v ON_ERROR_STOP=1 --echo-all -P pager=off 2>&1'
```

- 最初は `docker exec -i … psql … > log 2>&1` で流しましたが、エラー（3-5）がログの中で実際より後ろに出ました。`docker exec` が、標準出力と標準エラー出力を別々にホストへ送るためと考えています。
- そこで、コンテナの中で `2>&1` でまとめ、`stdbuf -oL` で行ごとに書き出すようにしたところ、順番が合いました（`log/03-latest.log` の 3-5）。
- 3-5 はわざとエラーにする SQL なので、その前後だけ `\set ON_ERROR_STOP off`・`on` で切り替えています。

5節の2つのセッションは、A をバックグラウンドで起動し、B を先頭の `SELECT pg_sleep(1)` で1秒遅らせて、A の `UPDATE` が先に走るようにしました。A はコミットの前に `pg_sleep(4)` で待ちます。`run.sh` は3回流しました（ログの順番を直すため）。B の `UPDATE` が A の `COMMIT` の直後まで約3秒待ったことは3回とも同じで、`UPDATE 0` と、そのあとの SELECT が DONE になることは1回目と3回目のログで確かめました。残しているのは3回目のログです。

## 確かめたことと結果

| 番号 | 確かめたこと | 結果 |
| --- | --- | --- |
| 1-1・1-2 | INNER と LEFT | INNER は 4行（105 が出ない）、LEFT は 5行（105 の `name` は NULL） |
| 1-3・1-4 | LEFT JOIN の条件を `ON` と `WHERE` に書く | `ON` は Tanaka が NULL で残る3行、`WHERE` は Tanaka が消える2行 |
| 2-1〜2-4 | `GROUP BY`、`count(*)` と `count(列)`、`FILTER`、`HAVING` | LEFT JOIN のあとの Tanaka は `count(*)` が 1、`count(s.id)` が 0 |
| 2-5・2-6 | 対象が0行のとき、0件のグループ | `count` は 0、`sum` は NULL。0件のグループの行は出ない |
| 3-1〜3-4 | `DISTINCT ON` と `row_number()` で最新行 | どちらも 101→1、102→3、103→5、104→7（同着は `id DESC`）。105 は LEFT JOIN で NULL |
| 3-5 | `DISTINCT ON` と `ORDER BY` の不一致 | `ERROR:  SELECT DISTINCT ON expressions must match initial ORDER BY expressions` |
| 4-1〜4-6 | `RETURNING`、`WITH` で更新前と更新後、`WHERE` の付け忘れ | `UPDATE` の `RETURNING` は更新後の値。`WITH` で 2026-12-14 → 2026-12-21。`WHERE` なしは `UPDATE 5`。`ROLLBACK` で元どおり |
| 5 | Read Committed での読み・書き | B の `SELECT` は待たずに SCHEDULED。B の `UPDATE` は A の `COMMIT` まで約3秒待ち、`WHERE` を評価し直して `UPDATE 0`。B の次の `SELECT` は DONE |

## 実行環境

| 項目 | 内容 |
| --- | --- |
| ホスト | Windows 11、Git Bash、Docker Desktop（WSL2） |
| データベース | `PostgreSQL 14.2 (Debian 14.2-1.pgdg110+1)`。`default_transaction_isolation` は `read committed`、`TimeZone` は `Etc/UTC`（`log/environment.log`） |
| ログの時刻 | 5節の時刻は、コンテナの UTC |
