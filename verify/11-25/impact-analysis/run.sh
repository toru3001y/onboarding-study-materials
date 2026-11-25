#!/usr/bin/env bash
# 11/25 の資料（機能追加の進め方）の実測。結果は log/ に残す。Git Bash で実行する。
# DB・Docker は使わない。Eclipse の画面も操作しない（コンパイラとフォーマッタは、Eclipse の plugins の jar を直接呼ぶ）。
set -u
cd "$(dirname "$0")"

export JAVA_HOME='C:\pleiades\2026-09\java\17'
export MAVEN_OPTS='-Dfile.encoding=UTF-8'   # ログの日本語の文字化けを避ける（11/20 と同じ）
MVN=/c/tools/apache-maven-3.10.0/bin/mvn
JAVA=/c/pleiades/2026-09/java/17/bin/java
PLUGINS=C:/pleiades/2026-09/eclipse/plugins
ECJ=$PLUGINS/org.eclipse.jdt.core.compiler.batch_3.46.150.v20260915-1555.jar
# Eclipse のワークスペースの JDT の設定（読むだけ。フォーマッタの設定を取り出す）
WS_PREFS='C:/pleiades/2026-09/workspace/.metadata/.plugins/org.eclipse.core.runtime/.settings/org.eclipse.jdt.core.prefs'
FORMATTER_CP=$(printf "$PLUGINS/%s;" \
  org.eclipse.jdt.core_3.47.50.v20260915-1555.jar \
  org.eclipse.jdt.core.compiler.batch_3.46.150.v20260915-1555.jar \
  org.eclipse.equinox.common_3.21.0.v20260604-1221.jar \
  org.eclipse.text_3.14.800.v20260815-0849.jar \
  org.eclipse.core.runtime_3.35.0.v20260623-1631.jar \
  org.eclipse.core.jobs_3.15.900.v20260604-0622.jar \
  org.eclipse.core.contenttype_3.9.900.v20260617-0626.jar \
  org.eclipse.core.resources_3.24.100.v20260812-0827.jar \
  org.eclipse.osgi_3.24.300.v20260721-1251.jar \
  org.eclipse.equinox.preferences_3.12.100.v20251111-0704.jar \
  org.osgi.service.prefs_1.1.2.202109301733.jar)

mkdir -p log

# 0. 環境
{ "$JAVA" -version; "$MVN" -v; git --version; "$JAVA" -jar "$ECJ" -version; } > log/environment.log 2>&1

# 1. 変更前のテスト
"$MVN" -B test > log/mvn-test.log 2>&1
echo "1 mvn test: exit $?"

# 2. テキスト検索（資料 1.3 節）。--untracked は、まだコミットしていないファイルも探すため
{
  echo '$ git grep --untracked -n -w CONFIRMED -- src frontend'
  git grep --untracked -n -w CONFIRMED -- src frontend
  echo
  echo '$ git grep --untracked -n -F "schedule.status." -- src'
  git grep --untracked -n -F "schedule.status." -- src
} > log/grep.log 2>&1
echo "2 grep: done"

# 3. enum に定数を足したとき（資料 1.4 節）
#    scenario/ の上書きファイルを、target/scenario/<step>/ にコピーした作業用の複製に重ねる
prepare() {
  local dir=$1; shift
  rm -rf "$dir"; mkdir -p "$dir"
  cp -r pom.xml src "$dir"/
  for overlay in "$@"; do cp -r "scenario/$overlay/." "$dir"/; done
}
prepare target/scenario/step1 step1-add-constant
"$MVN" -B -f target/scenario/step1/pom.xml compile > log/step1-compile.log 2>&1
echo "3 step1 compile: exit $?"
prepare target/scenario/step2 step1-add-constant step2-fix-next-statuses
"$MVN" -B -f target/scenario/step2/pom.xml test > log/step2-test.log 2>&1
echo "3 step2 test: exit $?"

# 4. Eclipse のコンパイラ（ECJ）で、同じソースを警告の設定を変えてコンパイルする（資料 1.4 節）
"$MVN" -B -q -f target/scenario/step2/pom.xml \
  org.apache.maven.plugins:maven-dependency-plugin:3.11.0:build-classpath \
  -Dmdep.outputFile="$(pwd -W)/target/scenario/classpath.txt" > log/classpath.log 2>&1
CP=$(cat target/scenario/classpath.txt)
# 比較：javac を直接 -Xlint:all で呼ぶ（Maven の compilerArgs と同じ指定。出力は CP932 なので UTF-8 に変換する）
rm -rf target/javac-check; mkdir -p target/javac-check
{
  echo '$ javac --release 17 -Xlint:all ... target/scenario/step2/src/main/java/**/*.java'
  /c/pleiades/2026-09/java/17/bin/javac --release 17 -Xlint:all -encoding UTF-8 -d target/javac-check -cp "$CP" \
    $(find target/scenario/step2/src/main/java -name '*.java') 2>&1 | iconv -f CP932 -t UTF-8
  echo "(exit ${PIPESTATUS[0]})"
} > log/javac-xlint-step2.log 2>&1
for src in baseline:src/main/java step2:target/scenario/step2/src/main/java; do
  name=${src%%:*}; dir=${src#*:}
  for p in ide-default pedantic; do
    "$JAVA" -jar "$ECJ" -17 -encoding UTF-8 -proc:none -d none -cp "$CP" -properties "ecj/$p.prefs" "$dir" \
      > "log/ecj-$name-$p.log" 2>&1
    echo "4 ecj $name $p: exit $?"
  done
done

# 5. 差分の自己レビュー（資料 3 節）。target/diff-demo に、使い捨ての Git リポジトリを作る
#    （グローバルの設定は変えない。名前・メールアドレス・改行コードは -c でこのコマンドだけに渡す）
D=target/diff-demo
rm -rf "$D"; mkdir -p "$D"
g() { git -C "$D" -c user.name=study -c user.email=study@example.invalid -c core.autocrlf=false "$@"; }
cp src/main/java/com/example/permit/schedule/ScheduleStatusRule.java "$D"/
g init -q -b main && g add . && g commit -q -m base
# 5-1. 本来の変更だけ（step2 の nextStatuses の3行）
cp scenario/step2-fix-next-statuses/src/main/java/com/example/permit/schedule/ScheduleStatusRule.java "$D"/
{ echo '$ git diff --stat'; g diff --stat; } > log/diff-1-change-only.log 2>&1
# 5-2. そのあと、ファイル全体を Eclipse のフォーマッタで整形し、1行の行末に空白を残す
"$JAVA" -Dfile.encoding=UTF-8 -cp "$FORMATTER_CP" formatter/FormatWithWorkspaceSettings.java \
  "$WS_PREFS" "$D/ScheduleStatusRule.java" "$D/ScheduleStatusRule.java" > log/formatter.log 2>&1
echo "5 formatter: exit $?"
sed -i 's/return color;$/return color; /' "$D/ScheduleStatusRule.java"
{
  echo '$ git diff --stat'; g diff --stat; echo
  echo '$ git diff -w --stat'; g diff -w --stat; echo
  echo '$ git diff -w'; g diff -w; echo
  echo '$ git diff --check'; g diff --check; echo "(exit $?)"
} > log/diff-2-formatted.log 2>&1
echo "5 diff: done"
