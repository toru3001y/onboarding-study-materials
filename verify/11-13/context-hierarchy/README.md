# verify/11-13/context-hierarchy

`11-13_午後_座学資料_コンテキスト階層.md` の記述を確かめるプロジェクト（WAR）。permit-app と同じ `AppInitializer` の構成に、実測用のクラスを足している。

```
com.example.permit
├─ config   AppInitializer / RootConfig（service をスキャン）/ WebConfig（web をスキャン）
│           DoubleScanConfig（プロファイル double-scan のときだけ、WebConfig から service もスキャン）
├─ service  ReceiptNumberService（生成時に [verify] ... created を標準出力に出す）
│           ReverseLookupService（プロファイル reverse のときだけ登録。Controller をコンストラクタで要求する）
└─ web      ContextReportController（GET /contexts で、自分のコンテキストと親の中身を返す）
```

## 確かめたこと

### spring-test（`mvn package` で実行）

| テスト | 確かめたこと | 結果 |
| --- | --- | --- |
| `HierarchyTest`（3件） | `@ContextHierarchy` で Root → Servlet の親子を作ったとき、子から親の Bean を取れるか、親から子の Bean が見えるか | 子から取れる。親からは見えない（`getBeanNamesForType` が0件） |
| `DoubleScanTest`（2件） | 子でも service をスキャンしたとき | 親と子に別々のインスタンスができ、Controller には子のものが注入された |
| `ReverseReferenceTest` | Root の Bean が Controller を要求したとき | `UnsatisfiedDependencyException` ← `NoSuchBeanDefinitionException: No qualifying bean of type 'com.example.permit.web.ContextReportController'` |

### 実際の Tomcat（`study-tomcat`）

1つの WAR を、Context 記述子で3つのパスに配備した。プロファイルは、記述子の `<Parameter name="spring.profiles.active">`（ServletContext の init-param）で指定した。

| パス | 記述子 | プロファイル | 結果 |
| --- | --- | --- | --- |
| `/ctx` | `tomcat/ctx.xml` | なし | 起動。Controller の Service は Root のものと同じインスタンス（`same instance : true`） |
| `/ctx-double` | `tomcat/ctx-double.xml` | `double-scan` | 起動。`ReceiptNumberService created` が2回出て、Controller の Service は Root のものと別（`same instance : false`） |
| `/ctx-reverse` | `tomcat/ctx-reverse.xml` | `reverse` | Root の起動に失敗し、`Context [/ctx-reverse] startup failed due to previous errors`。`/ctx-reverse/contexts` は 404 |

## 実行コマンド

```bash
export JAVA_HOME='C:\pleiades\2026-09\java\17'
mvn -B package                       # テスト6件と target/ctx.war → log/mvn-package.log

docker run -d --name study-tomcat -p 8080:8080 tomcat:9.0-jdk17-temurin
export MSYS_NO_PATHCONV=1            # Git Bash がコンテナ内のパスを Windows のパスに変換しないようにする
docker exec study-tomcat mkdir -p /opt/wars /usr/local/tomcat/conf/Catalina/localhost
docker cp target/ctx.war study-tomcat:/opt/wars/ctx.war
docker cp tomcat/ctx.xml        study-tomcat:/usr/local/tomcat/conf/Catalina/localhost/ctx.xml
docker cp tomcat/ctx-double.xml study-tomcat:/usr/local/tomcat/conf/Catalina/localhost/ctx-double.xml
docker cp tomcat/ctx-reverse.xml study-tomcat:/usr/local/tomcat/conf/Catalina/localhost/ctx-reverse.xml

curl http://localhost:8080/ctx/contexts           # → log/curl-contexts.log
curl http://localhost:8080/ctx-double/contexts
curl http://localhost:8080/ctx-reverse/contexts
docker logs study-tomcat                          # → log/tomcat-startup.log
docker cp study-tomcat:/usr/local/tomcat/logs/localhost.2026-11-24.log log/tomcat-localhost.log
docker stop study-tomcat
```

- WAR を `webapps/`（Host の appBase）の外に置いたのは、Context 記述子の `docBase` は appBase の外を指すときだけ設定できるため（[一次情報：Tomcat 9 The Context Container の docBase](https://tomcat.apache.org/tomcat-9.0-doc/config/context.html)）。
- `curl-contexts.log` の `next number` は、1回目の呼び出しの値。

## ログの見どころ

- `log/tomcat-startup.log`
  - 42〜99行目：`/ctx-reverse` の失敗。`Context initialization failed` と `Caused by: ...NoSuchBeanDefinitionException`
  - 103〜107行目：`/ctx-double` で `ReceiptNumberService created` が2回出る（1回目は Root の初期化中、2回目は `Initializing Servlet 'dispatcher'` のあと）
- `log/tomcat-localhost.log`：`1 Spring WebApplicationInitializers detected on classpath`（`ServletContext#log` の出力は `localhost.*.log` に出る）

## 依存関係と環境

| 項目 | 値 | 根拠 |
| --- | --- | --- |
| 依存 | permit-app と同じ（`spring-webmvc`・`spring-test` 5.3.20、`junit-jupiter` 5.10.2、`javax.servlet-api` 4.0.1 provided） | 指示書 3.2 |
| Tomcat | `tomcat:9.0-jdk17-temurin`（`sha256:3a78549294409e66975d1a02507be2dc42561877d52f8dbe62f0fca196d199d6`）。ログ上は Apache Tomcat/9.0.124、JVM 17.0.21.1+2 | 指示書 3.3・3.4 |
| ホストの JDK・Maven | Temurin 17.0.20.1、Maven 3.10.0 | ― |
| 実行日 | 2026-11-24 | ― |

`study-tomcat` は停止したまま残している（削除していない）。
