#!/usr/bin/env bash
# study-postgres（postgres:14.2）の study データベースで、sql/ の SQL を順に流し、出力を log/ に残す。
# コンテナの中の psql で、Unix ソケット経由で接続する（パスワードは使わない。11/22 の資料1節）。
set -u
cd "$(dirname "$0")"
# エラー（標準エラー出力）と結果の順番が入れ替わらないように、コンテナの中で 2>&1 でまとめ、
# stdbuf -oL で psql の標準出力を行ごとに書き出す
PSQL=(docker exec -i study-postgres sh -c 'exec stdbuf -oL psql -U postgres -d study -v ON_ERROR_STOP=1 --echo-all -P pager=off 2>&1')

"${PSQL[@]}" > log/environment.log 2>&1 <<'SQL'
SELECT version();
SHOW default_transaction_isolation;
SHOW TimeZone;
SELECT current_database(), current_user;
SQL
echo "environment: exit $?"

for f in 00-schema 01-join 02-aggregate 03-latest 04-update; do
  "${PSQL[@]}" < "sql/$f.sql" > "log/$f.log" 2>&1
  echo "$f: exit $?"
done

# 5節：2つのセッションを同時に動かす（B は先頭の pg_sleep(1) で A の UPDATE を待つ）
"${PSQL[@]}" < sql/05-session-a.sql > log/05-session-a.log 2>&1 &
A=$!
"${PSQL[@]}" < sql/05-session-b.sql > log/05-session-b.log 2>&1
echo "05-session-b: exit $?"
wait "$A"
echo "05-session-a: exit $?"

# 最後に初期データの状態へ戻す（スキーマ verify_1124 は残す）
"${PSQL[@]}" < sql/00-schema.sql > log/99-reset.log 2>&1
echo "99-reset: exit $?"
