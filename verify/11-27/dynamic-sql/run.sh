#!/usr/bin/env bash
# 11/27 の資料（動的SQLとページング）の実測。結果は log/ に残す。Git Bash で実行する。
# 前提：docker start study-postgres 済み。STUDY_PG_PASSWORD を設定してから実行する（README の「動かし方」）。
set -u
cd "$(dirname "$0")"

export JAVA_HOME='C:\pleiades\2026-09\java\17'
export MAVEN_OPTS='-Dfile.encoding=UTF-8'   # Maven の出力の文字化けを避ける（11/20 と同じ）
MVN=/c/tools/apache-maven-3.10.0/bin/mvn
mkdir -p log

# DB の版と、LIKE の ESCAPE '\' の書き方に関わる設定（資料2節）
docker exec study-postgres psql -U postgres -d study -At \
  -c "SELECT version()" -c "SHOW standard_conforming_strings" -c "SHOW server_encoding" > log/environment.log 2>&1
cat log/environment.log

# 全部のテスト
"$MVN" -B test > log/mvn-test.log 2>&1
echo "mvn test: exit $?"

# ORDER BY のない SELECT の順番が、実行ごとに変わるかを見る（資料4節）。PitfallTest だけを3回流す
for i in 1 2 3; do
  "$MVN" -B test -Dtest=PitfallTest > "log/mvn-test-pitfall-$i.log" 2>&1
  echo "PitfallTest $i: exit $?"
done
grep -a -h '^\[4-' log/mvn-test.log log/mvn-test-pitfall-*.log > log/order-summary.log
cat log/order-summary.log

# テストのあと、テーブルが空か
docker exec study-postgres psql -U postgres -d study -At \
  -c "SELECT 'rows in verify_1127.review_schedule: ' || count(*) FROM verify_1127.review_schedule" > log/after-test.log 2>&1
cat log/after-test.log
