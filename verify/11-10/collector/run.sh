#!/usr/bin/env bash
# 11/10 午後の資料（Collector）の実測。結果は log/ に残す。Git Bash で実行する。
set -u
cd "$(dirname "$0")"

export JAVA_HOME='C:\pleiades\2026-09\java\17'
export MAVEN_OPTS='-Dfile.encoding=UTF-8'   # Maven の出力の文字化けを避ける（11/20 と同じ）
MVN=/c/tools/apache-maven-3.10.0/bin/mvn
JAVAC=/c/pleiades/2026-09/java/17/bin/javac
mkdir -p log

# テスト（main のクラスもここでコンパイルされる）
"$MVN" -B test > log/mvn-test.log 2>&1
echo "mvn test: exit $?"

# counting() の結果を Map<String, Integer> で受けたとき（資料2節）。javac の出力は CP932 なので UTF-8 に変換する
out=$(mktemp -d)
"$JAVAC" -encoding UTF-8 -cp target/classes -d "$out" scenario/IntegerCount.java 2>&1 | iconv -f CP932 -t UTF-8 > log/javac-integer-count.log
echo "javac exit: ${PIPESTATUS[0]}" >> log/javac-integer-count.log
rm -rf "$out"
cat log/javac-integer-count.log
