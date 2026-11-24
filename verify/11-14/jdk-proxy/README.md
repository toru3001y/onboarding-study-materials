# verify/11-14/jdk-proxy

`11-14_座学資料_アノテーション・リフレクション・JDKプロキシ.md` の記述を確かめるプロジェクト。Spring は使わず、JDK 17 の `java.lang.annotation` と `java.lang.reflect` だけで確かめる。

題材は、審査担当者（`REVIEWER`）だけが呼べるメソッドに付ける `@ReviewerOnly` と、呼ぶ前に役割を確かめるプロキシ（`ReviewerOnlyHandler`）。

## 確かめたこと

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `AnnotationTest#RUNTIMEのアノテーションは…` | `@Retention(RUNTIME)` の注釈を `Method#getAnnotation` で読む | 読めた。値（`"承認"`）も取れた |
| `AnnotationTest#Retentionを書き忘れると…` | `@Retention` のない注釈を読む | `null`。`getAnnotations()` も空。`javap` ではクラスファイルの `RuntimeInvisibleAnnotations` に入っていた（`log/javap-ReviewServiceImpl.log`） |
| `AnnotationTest#インターフェースのメソッドの注釈は…`、`#実装クラスのメソッドの注釈は…` | インターフェースのメソッドと実装クラスのメソッドで、注釈が見えるか | 付けた側のメソッドからしか見えない |
| `AnnotationTest#Targetに合わない場所に…` | `@Target(METHOD)` の注釈をフィールドに付ける | コンパイルエラー。日本語ロケールでは「注釈型はこの種類の宣言に使用できません」、英語では `annotation type not applicable to this kind of declaration`（`log/javac-target-error.log`） |
| `ProxyTest#プロキシのクラスを調べる` | プロキシのクラス名、親クラス、インターフェース | `jdk.proxy2.$Proxy10`、親は `java.lang.reflect.Proxy`、インターフェースは `ReviewService` |
| `ProxyTest#審査担当者なら…`、`#申請者は…` | `@ReviewerOnly` の付いた `approve` を役割ごとに呼ぶ | REVIEWER は通り、APPLICANT は `SecurityException` |
| `ProxyTest#実装クラスにだけ付けた注釈は…` | 実装クラスにだけ `@ReviewerOnly` がある `reject` を APPLICANT で呼ぶ | **素通りした**（`invoke` に渡る `Method` はインターフェースのもの） |
| `ProxyTest#実装クラスのメソッドも見れば…` | ハンドラで実装クラスのメソッドも調べる | `SecurityException` で止まった |
| `ProxyTest#toStringもハンドラに来る` | `toString()`・`hashCode()` を呼ぶ | どちらもハンドラに来た（`Object#toString`、`Object#hashCode`） |
| `ProxyTest#自分自身のメソッド呼び出しは…` | `approveAll` の中で `this.approve(...)` を呼ぶ | ハンドラに来たのは `approveAll` だけ。APPLICANT でも承認できてしまった |
| `ProxyTest#本物が投げた例外は…` | ハンドラで `InvocationTargetException` を外す | `IllegalArgumentException` がそのまま届いた |
| `ProxyTest#InvocationTargetExceptionをそのまま…` | 外さずに投げる（`NaiveHandler`） | `UndeclaredThrowableException` ← `InvocationTargetException` ← `IllegalArgumentException` |
| `ProxyTest#インターフェースでないクラスを…` | クラスを渡す | `IllegalArgumentException: com.example.permit.review.NoticeWriter is not an interface` |
| `ProxyTest#sealedなインターフェースには…` | sealed のインターフェースを渡す | `IllegalArgumentException: ...ProxyTest$NoticeChannel is a sealed interface` |
| `ProxyTest#プロキシを実装クラスにキャストすると…` | プロキシを `ReviewServiceImpl` にキャストする | `ClassCastException`（全文は `log/mvn-test.log`） |

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B test                                  # → log/mvn-test.log（17件）

# クラスファイルに注釈がどう入っているか
javap -v -cp target/classes com.example.permit.review.ReviewServiceImpl \
  | grep -E 'RuntimeVisibleAnnotations|RuntimeInvisibleAnnotations|ReviewerOnly'   # → log/javap-ReviewServiceImpl.log

# @Target 違反のコンパイルエラーを英語で出す（FieldUse.java は log/javac-target-error.log の冒頭のとおり）
javac -J-Duser.language=en -cp target/classes -d target/fielduse target/fielduse/FieldUse.java   # → log/javac-target-error.log
```

`javap`・`javac` は `C:\pleiades\2026-09\java\17\bin` のものを使った。

## 依存関係と環境

| 項目 | 値 |
| --- | --- |
| 依存 | `junit-jupiter` 5.10.2（`junit-bom`）だけ |
| プラグイン | maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1（11/13 の verify と同じ） |
| JDK | Temurin 17.0.20.1 |
| Maven | 3.10.0 |
| OS | Windows 11（ロケール ja_JP） |
| 実行日 | 2026-11-24 |
