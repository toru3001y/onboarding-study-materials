#!/usr/bin/env bash
# 11/11 午前の資料（例外とスタックトレース）の実測。結果は log/ に残す。Git Bash で実行する。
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

# checked 例外のコンパイルエラー（資料1節）。javac の出力は CP932 なので UTF-8 に変換する
: > log/javac-checked.log
for f in UnreportedChecked CheckedInLambda CatchNeverThrown; do
  out=$(mktemp -d)
  echo "==== scenario/$f.java" >> log/javac-checked.log
  "$JAVAC" -encoding UTF-8 -cp target/classes -d "$out" "scenario/$f.java" 2>&1 | iconv -f CP932 -t UTF-8 >> log/javac-checked.log
  echo "javac exit: ${PIPESTATUS[0]}" >> log/javac-checked.log
  rm -rf "$out"
done
cat log/javac-checked.log
