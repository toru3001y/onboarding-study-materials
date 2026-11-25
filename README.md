# onboarding-study-materials

参画前学習（2026-11-09〜11-30）の座学資料・演習問題・解答例と、学習スケジュールをまとめたリポジトリです。

前提とする構成は、Java 17、Spring Framework 5.3.20（Spring Bootは使わない）、Tomcat 9（Servlet 4.0、javax名前空間）、JUnit 5.10.2、PostgreSQL 14.2、Vue.js 2.6.12（Options API）です。詳しくは [schedule/参画前学習スケジュール.md](schedule/参画前学習スケジュール.md) を見てください。

## 構成

| 場所 | 中身 |
| --- | --- |
| [座学資料作成_指示書.md](座学資料作成_指示書.md) | 座学資料を作るときの指示書（Claude Code向け） |
| [schedule/](schedule/) | 参画前学習スケジュール |
| [materials/](materials/) | 日ごとの座学資料・演習問題・解答例 |
| `verify/` | 座学資料の記述を実測で確かめたMavenプロジェクト（`verify/<MM-DD>/<テーマ>/`）。0章以降で作る |

## 資料の一覧

日付はスケジュール上の日付です。学習が遅れても、ファイル名の日付は変えません。

| 日付 | テーマ | 座学資料 | 演習問題 | 解答例 |
| --- | --- | --- | --- | --- |
| 11/9（月）午前 | Java 17の言語機能 | [座学資料](materials/11-09_午前_座学資料_Java17言語機能.md) | [演習問題](materials/11-09_午前_演習問題_Java17言語機能.md) | [解答例](materials/11-09_午前_解答例_Java17言語機能.md) |
| 11/9（月）午後 | OOPとジェネリクス | [座学資料](materials/11-09_午後_座学資料_OOPとジェネリクス.md) | [演習問題](materials/11-09_午後_演習問題_OOPとジェネリクス.md) | [解答例](materials/11-09_午後_解答例_OOPとジェネリクス.md) |
| 11/10（火）午前 | Stream | [座学資料](materials/11-10_午前_座学資料_Stream.md) | ― | ― |
| 11/10（火）午後 | Collector | [座学資料](materials/11-10_午後_座学資料_Collector.md) | ― | ― |
| 11/11（水）午前 | 例外とスタックトレース | [座学資料](materials/11-11_午前_座学資料_例外とスタックトレース.md) | ― | ― |
| 11/11（水）午後 | java.time | [座学資料](materials/11-11_午後_座学資料_java.time.md) | ― | ― |
| 11/12（木） | 現場構成の再現 | [座学資料](materials/11-12_座学資料_現場構成の再現.md) | [演習問題](materials/11-12_演習問題_現場構成の再現.md) | [解答例](materials/11-12_解答例_現場構成の再現.md) |
| 11/13（金）午前 | DI | [座学資料](materials/11-13_午前_座学資料_DI.md) | ― | ― |
| 11/13（金）午後 | コンテキスト階層 | [座学資料](materials/11-13_午後_座学資料_コンテキスト階層.md) | ― | ― |
| 11/14（土） | アノテーション・リフレクション・JDK プロキシ | [座学資料](materials/11-14_座学資料_アノテーション・リフレクション・JDKプロキシ.md) | ― | ― |
| 11/16（月）午前 | Spring AOP | [座学資料](materials/11-16_午前_座学資料_SpringAOP.md) | ― | ― |
| 11/16（月）午後 | `@Transactional` | [座学資料](materials/11-16_午後_座学資料_Transactional.md) | ― | ― |
| 11/17（火）午前 | Spring MVC | [座学資料](materials/11-17_午前_座学資料_SpringMVC.md) | ― | ― |
| 11/17（火）午後 | JSON と入力チェック | [座学資料](materials/11-17_午後_座学資料_JSONと入力チェック.md) | ― | ― |
| 11/18（水）午前 | 例外処理と Interceptor・Filter | [座学資料](materials/11-18_午前_座学資料_例外処理とInterceptor・Filter.md) | ― | ― |
| 11/18（水）午後 | リクエストの流れ | [座学資料](materials/11-18_午後_座学資料_リクエストの流れ.md) | ― | ― |
| 11/19（木）午前 | JUnit 5 | [座学資料](materials/11-19_午前_座学資料_JUnit5.md) | ― | ― |
| 11/19（木）午後 | Mockito とスタブ | [座学資料](materials/11-19_午後_座学資料_Mockitoとスタブ.md) | ― | ― |
| 11/20（金） | Spring TestContext・MockMvc | [座学資料](materials/11-20_座学資料_TestContextとMockMvc.md) | ― | ― |
| 11/22（日） | Docker の準備（postgres・tomcat） | [座学資料](materials/11-22_座学資料_Docker準備.md) | ― | ― |
| 11/23（月・祝） | AI 生成テストのレビュー観点 | [座学資料](materials/11-23_座学資料_AI生成テストのレビュー観点.md) | ― | ― |
| 11/24（火）午前 | PostgreSQL 14 の SQL | [座学資料](materials/11-24_午前_座学資料_PostgreSQL14.md) | ― | ― |
| 11/24（火）午後 | JdbcTemplate と `@Sql` | [座学資料](materials/11-24_午後_座学資料_JdbcTemplateとSql.md) | ― | ― |
| 11/25（水） | 機能追加の進め方 | [座学資料](materials/11-25_座学資料_機能追加の進め方.md) | ― | ― |
| 11/26（木） | 不具合調査とリモートデバッグ | [座学資料](materials/11-26_座学資料_不具合調査とリモートデバッグ.md) | ― | ― |
| 11/27（金） | 動的SQLとページング | [座学資料](materials/11-27_座学資料_動的SQLとページング.md) | ― | ― |
| 11/28（土） | Vue 2.6 の Options API | [座学資料](materials/11-28_座学資料_Vue2.6のOptionsAPI.md) | ― | ― |
| 11/29（日） | DevTools での切り分け | [座学資料](materials/11-29_座学資料_DevToolsでの切り分け.md) | ― | ― |

11/10・11/11 と 11/13以降は、座学資料と、その記述を確かめた `verify/` のプロジェクトを作っています。演習はスケジュールの「課題」に沿って `permit-app` で行います。

| 日付 | verify/ のプロジェクト | 確かめたこと |
| --- | --- | --- |
| 11/10 | [verify/11-10/stream](verify/11-10/stream/) | 終端操作の前後、要素ごとに最後まで流れる順番と `sorted` での変化、`findFirst`・`anyMatch`・`allMatch`・`noneMatch`・無限のストリームと `limit` で評価される回数、空のストリームの `allMatch`、ストリームの再利用、`count()` で `peek` が呼ばれない場合（JDK・JUnit だけ） |
| 11/10 | [verify/11-10/collector](verify/11-10/collector/) | `Stream.toList()`・`Collectors.toList()`・`toUnmodifiableList()` の違い、`groupingBy` + `counting` の型と順番と0件のキー、null のキー、`partitioningBy`、`toMap` のキーの重複・マージ関数・値が null、`Optional` の例外と `orElse` の評価、`findFirst` と null（JDK・JUnit だけ） |
| 11/11 | [verify/11-11/exception](verify/11-11/exception/) | checked 例外の3つのコンパイルエラー（ストリームのラムダの中を含む、javac）、3層で包み直したときの `printStackTrace`（`Caused by:` と `... n more`）、`getCause()` での原因のたどり方、try-with-resources の close の順番・suppressed 例外・catch と finally の順番、原因を付けない包み直しと握りつぶし（JDK・JUnit だけ） |
| 11/11 | [verify/11-11/java-time](verify/11-11/java-time/) | 同じ時点の各型での表し方、夏時間での `OffsetDateTime` と `ZonedDateTime` の違い、`plusMonths`・`plusYears` の月末・うるう日の丸め、`Period` と `ChronoUnit` の違い、`ResolverStyle` ごとの存在しない日付の解析、`yyyy` と STRICT、桁数とロケール、`Clock` と「今日」のタイムゾーン（JDK・JUnit だけ） |
| 11/13 | [verify/11-13/di-resolution](verify/11-13/di-resolution/) | コンストラクタインジェクション、`NoSuchBean`・`NoUnique` のログ、`@Primary`・`@Qualifier`、引数名での解決 |
| 11/13 | [verify/11-13/property-profile](verify/11-13/property-profile/) | `@PropertySource`・`Environment`・`@Value`、文字コード、`@Profile` の指定方法 |
| 11/13 | [verify/11-13/context-hierarchy](verify/11-13/context-hierarchy/) | Root と Servlet の親子、見える方向、二重スキャン（spring-test と Docker の Tomcat 9） |
| 11/14 | [verify/11-14/jdk-proxy](verify/11-14/jdk-proxy/) | `@Retention`・`@Target`、注釈の見え方、`Proxy`・`InvocationHandler`、例外の包まれ方、インターフェースがないときの結果 |
| 11/16 | [verify/11-16/aop-proxy](verify/11-16/aop-proxy/) | `@EnableAspectJAutoProxy`・`@Aspect`、アドバイスの順番、ポイントカットの書き間違い、JDK プロキシと CGLIB、自己呼び出し |
| 11/16 | [verify/11-16/transactional](verify/11-16/transactional/) | `@EnableTransactionManagement`、ロールバックの規則、効かない典型例（Docker の PostgreSQL 14.2） |
| 11/17 | [verify/11-17/mvc-api](verify/11-17/mvc-api/) | 引数の受け取りと型変換の失敗、`ResponseEntity`、Jackson の登録条件と `LocalDate`、`@Valid`（MockMvc と Docker の Tomcat 9） |
| 11/17 | [verify/11-17/validator-jakarta-mistake](verify/11-17/validator-jakarta-mistake/) | Hibernate Validator 7.0.7 を誤って入れたときの振る舞い（比較用。手本にしない） |
| 11/18 | [verify/11-18/mvc-advice](verify/11-18/mvc-advice/) | 例外の種類ごとに拾うハンドラー、Filter・Interceptor の呼び出し順、CORS、`CharacterEncodingFilter`、スタックトレース（MockMvc と Docker の Tomcat 9） |
| 11/19 | [verify/11-19/junit-mockito](verify/11-19/junit-mockito/) | `@Nested` とライフサイクルの順、`assertThrows`、引数ソース、Mockito の既定値・厳格なスタブ・`@InjectMocks`、タイムアウトのスタブ、モックの戻り値だけを確かめるテスト（Mockito 4.5.1） |
| 11/20 | [verify/11-20/test-context](verify/11-20/test-context/) | コンテキストのキャッシュが再利用・作り直しになる条件（ログで確認）、テストへの注入、`standaloneSetup` と `webAppContextSetup` での `@ControllerAdvice`・Interceptor・日付の設定の違い、キャッシュされたモックの Bean の状態 |
| 11/22 | [verify/11-22/docker-setup](verify/11-22/docker-setup/) | `postgres:14.2` の環境変数が効く条件と psql の認証、`tomcat:9.0-jdk17-temurin` の WAR の置き場所と URL、起動・停止・作り直しで残るもの、WAR の置き直しと再配備、Windows のシェルの違い（Maven ではない。ログと README だけ） |
| 11/23 | [verify/11-23/test-review](verify/11-23/test-review/) | 5つのレビュー観点ごとのダメなテストと直したテスト。わざと仕込んだ3つのバグ（境界値のずれ・状態遷移の漏れ・例外の握りつぶし）をプロファイルで差し替え、ダメなテストが見逃し、直したテストが検出することを確認。Boot・JUnit 5.11 の API・jakarta.validation-api が混ざったときの振る舞い |
| 11/24 | [verify/11-24/postgres-sql](verify/11-24/postgres-sql/) | 資料の SQL を `study-postgres` のスキーマ `verify_1124` ですべて実行。LEFT JOIN の条件を `ON` と `WHERE` に書いたときの違い、`count(*)` と `count(列)`、`DISTINCT ON` と `row_number()` での最新行と同着、`RETURNING` と `WITH` での更新前後、Read Committed で同じ行を2つのセッションから読む・更新したときの待ちと `WHERE` の再評価（Maven ではない。SQL とログ） |
| 11/24 | [verify/11-24/jdbc-template](verify/11-24/jdbc-template/) | 20件。`queryForObject` の0件・2件の例外、`IN (:ids)` の展開と空のリスト、`@Transactional` で2つのテーブルをまとめたときの途中の失敗・検査例外・`rollbackFor`、REQUIRED の内側の失敗を catch したときの `UnexpectedRollbackException`、REQUIRES_NEW、テストの `@Transactional` と `@Sql` のロールバックとその落とし穴（`@Commit`、REQUIRES_NEW、テストの中ではロールバックがまだ起きていない、SQL の失敗のあとの `25P02`） |
| 11/25 | [verify/11-25/impact-analysis](verify/11-25/impact-analysis/) | enum に定数を足したとき、Java のコードの参照と文字列の中だけにある箇所（SQL・properties・JSON・画面）の違い（`git grep`）、switch の4つの形でのコンパイラの反応（javac 17 と、Eclipse のコンパイラ ECJ の既定の設定・「default があっても警告」）、テストで見つかる書き漏れ、Eclipse のフォーマッタでファイル全体を整形したときの差分と `git diff -w`・`--check`（DB・Docker は使わない） |
| 11/27 | [verify/11-27/dynamic-sql](verify/11-27/dynamic-sql/) | 26件。条件のある項目だけで WHERE を組み立てたときに流れる SQL（条件なし・全条件・0件、ログで確認）、日付の境界と `timestamp` の列、文字列の連結での条件の書き換え、`(:x IS NULL OR …)` に型を指定しない null を渡したときの失敗（トランザクションの外と中）、`LIKE` の `%`・`_`・`\` のエスケープ、`LIMIT`/`OFFSET` の最終ページと範囲外、`count(*) OVER ()` の総件数、`ORDER BY` がない・一意でないときの順番の変化、`@Sql` のスクリプトの文字コード（Docker の PostgreSQL 14.2） |
| 11/26 | [verify/11-26/remote-debug](verify/11-26/remote-debug/) | `study-tomcat` を JDWP の3つの書き方で作り直し、Tomcat Wiki の `-Xdebug -Xrunjdwp:…address=8000…` が JDK 17 で起動するがホストから接続できないこと、`*:8000` なら接続できることを確認。Windows の `jdb -attach` が共有メモリになること、ブレークポイントでの `where`・`locals`。起動時の Bean のエラー3種のログの出る場所と `Caused by:` の連鎖 |
| 11/28 | [verify/11-28/vue-options](verify/11-28/vue-options/) | 資料のコード例を `vue@2.6.12` で動かして確認。`computed` のキャッシュ、`watch` が呼ばれる時点と `immediate`、親子のライフサイクルフックの順、prop の書き換えと警告、`$emit` とイベント名、画面の操作ごとの `methods` と API の呼び出し順、テンプレートの `?.` が vue-loader 15 の経路で止まること（Maven ではない。Node.js と jsdom で `npm test`） |

演習は、Eclipseのワークスペースにある別リポジトリのプロジェクトで行います。

- `java17-drill`：Java 17の練習問題（11/9〜11/11）
- `permit-app`：申請管理アプリ（11/12〜11/30）

## 読む順番

1. その日の**座学資料**を読む（平日は合計1.5時間、土日は30分が目安）
2. **演習問題**に取り組む。予想を書く欄がある問題は、実行する前に予想を書く
3. 自分の解答のテストがすべて通ってから、**解答例**を読む
4. 学習ログに、予想と違った点、つまずいた点を書く

完了条件を満たせなかった項目は、回収日（11/15、11/21）に回します。

## 根拠の表記ルール

0章以降で作る資料は、技術的な挙動を書いたすぐ後ろに、次のどれかで根拠を示します（[座学資料作成_指示書.md](座学資料作成_指示書.md) の「2. 根拠のルール」）。

| 表記 | 使う場面 | 書き方の例 |
| --- | --- | --- |
| [一次情報] | 公式ドキュメント・Javadoc・仕様書 | `[一次情報：Spring 5.3 Core 1.9.4](URL)` |
| [ソース] | Spring 5.3.20のソースコード | `[ソース：v5.3.20 DispatcherServlet.java L1040-1060](URL)` |
| [実測] | `verify/` で実行した結果 | `[実測：verify/11-13/qualifier]` |
| 【未確認】 | 一次情報も実測も得られなかった | 理由と、確かめる方法を併記する |

- 参照する一次情報は、バージョンを合わせる（Springは `docs/5.3.x` と `v5.3.20` タグ、JUnitは `5.10.2`、PostgreSQLは `docs/14`、Vueは `v2.vuejs.org`）
- 11/12の資料は、このルールより前に作ったため、独自の3段階（［ソース］［推論］［模型で実測］）で根拠を示している。意味は [11-12_解答例_現場構成の再現.md](materials/11-12_解答例_現場構成の再現.md) の「根拠の表し方」を参照
