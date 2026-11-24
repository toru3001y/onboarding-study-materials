# 11/16（月）午後 座学資料：`@Transactional` ― 「付けたのに効かない」を見抜く

午後の演習に入る前に読む資料です。`@Transactional` は、午前の Spring AOP と同じプロキシの仕組みで動いています。そのため、午前に見た「プロキシを通らないと動かない」がそのまま当てはまり、表には「ロールバックされない」という形で出ます。どんなときにロールバックされ、どんなときに `@Transactional` が黙って無視されるのかを、DB の行で確かめます。

## この資料の使い方

| 順 | 節 | 目安 |
|---|---|---|
| 0 | 書籍との違い | 3分 |
| 1 | `@EnableTransactionManagement` の `mode` と `proxyTargetClass` | 12分 |
| 2 | ロールバックの規則 | 12分 |
| 3 | 「付けたのに効かない」典型例 | 18分 |

- 各節は「何のための仕組みか → 構文とルール → 間違えやすい点 → 確認問題」の順に並んでいます。確認問題の解答は各節の末尾にあります。
- 根拠は、記述のすぐ後ろに次の形で示しています。
  - `[一次情報：…]`：Spring 5.3 リファレンス・Javadoc
  - Spring のリファレンスと Javadoc は、指示書のとおり `docs/5.3.x` の URL で示しています。この URL は現在 5.3.39 の内容です。引用した節の節番号と文面は、5.3.20 版（`docs/5.3.20/…`）と同じであることを照合済みです（2026-11-24 に照合）。
  - `[ソース：…]`：Spring Framework 5.3.20 のソースコード（GitHub の `v5.3.20` タグ）。0節だけ Spring Boot 3.2.0 のソース
  - `[実測：verify/11-16/transactional …]`：Docker の `study-postgres`（PostgreSQL 14.2）に対して実行した結果。ログはそこからコピーしています
- 題材は「通知の送信記録」テーブル `study_notice_log` です。11/24 の演習（申請の更新と審査履歴の追加）とは別にしています。
- リファレンスの節番号は、Spring 5.3 の [Data Access](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html) のものです。

### 今日の課題・完了条件との対応

| スケジュールの課題・完了条件 | この資料の節 |
|---|---|
| `@EnableTransactionManagement` の `mode` と `proxyTargetClass` の意味を Javadoc で確認する | 1 |
| インターフェースがある Service とない Service を用意し、注入された Bean のクラス名を比べる | 1（午前の資料4節も） |
| デバッガで注入された Bean の実際のクラス名を見て、JDK プロキシか CGLIB かを説明できる | 1 |
| 「`@Transactional` を付けたのに効かない」ときに疑うポイントを、一次情報を根拠に3つ挙げられる | 3（2も関係） |

---

## 0. 書籍との違い

Boot では、`@EnableTransactionManagement` も自動で構成され、`spring.aop.proxy-target-class` が未指定なら `proxyTargetClass = true`（CGLIB）になります [ソース：Boot v3.2.0 TransactionAutoConfiguration.java L81-84](https://github.com/spring-projects/spring-boot/blob/v3.2.0/spring-boot-project/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/transaction/TransactionAutoConfiguration.java#L81-L84)。現場（Boot なし）では自分で `@EnableTransactionManagement` を書き、`proxyTargetClass` の既定は `false` です（1節）。書籍が Boot を使っているかは【未確認】です（午前の資料0節と同じ）。

---

## 1. `@EnableTransactionManagement` の `mode` と `proxyTargetClass`

### 何のための仕組みか

`@EnableTransactionManagement` を書くと、`@Transactional` の付いた Bean がプロキシに包まれ、メソッドの前でトランザクションを始め、後でコミットかロールバックをします [一次情報：Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)（"you can make the bean instance transactional through an @EnableTransactionManagement annotation in a @Configuration class"）。

### 構文とルール

```java
@Configuration
@EnableTransactionManagement
@ComponentScan("com.example.permit.notice")
public class JdkTxConfig {

    @Bean
    public DataSource dataSource() {
        return new DriverManagerDataSource(URL, "postgres", System.getenv("STUDY_PG_PASSWORD"));
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
```

（パスワードは環境変数から読み、コードに書いていません。実際の verify では `DbConfig` に分けて `@Import` しています。）

`@EnableTransactionManagement` の主な属性です [一次情報：EnableTransactionManagement](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html)。

| 属性 | 既定 | 意味 |
|---|---|---|
| `mode` | `AdviceMode.PROXY` | トランザクションのアドバイスをどう適用するか。`PROXY` は**プロキシを通った呼び出しだけ**に割り込む。同じクラスの中からの呼び出しには割り込めず、`@Transactional` は無視される。より高度な割り込みが要るなら `AdviceMode.ASPECTJ` を検討する（"proxy mode allows for interception of calls through the proxy only. Local calls within the same class cannot get intercepted that way"） |
| `proxyTargetClass` | `false` | `true` なら CGLIB（サブクラス）、`false` なら JDK のインターフェースベースのプロキシ。`mode` が `PROXY` のときだけ意味を持つ。**`true` にすると、`@Transactional` の Bean だけでなく、プロキシが必要なすべての Spring 管理 Bean に影響する**（"Note that setting this attribute to true will affect all Spring-managed beans requiring proxying, not just those marked with @Transactional."） |
| `order` | `Ordered.LOWEST_PRECEDENCE` | 複数のアドバイスが掛かるときの、トランザクションのアドバイスの順番（午前の資料2節） |

`proxyTargetClass = false` でどちらのプロキシになるかは、午前の資料4節と同じ規則です（インターフェースがあれば JDK プロキシ、なければ CGLIB）。注入された Bean のクラス名です（`$Proxy` の番号と `$$` の後ろの値は実行ごとに変わります） [実測：verify/11-16/transactional `TxProxyKindTest`]。

```text
[proxyTargetClass=false] noticeLogService: jdk.proxy2.$Proxy25
[proxyTargetClass=false] noticeArchive: com.example.permit.notice.NoticeArchive$$EnhancerBySpringCGLIB$$d21f922e
[proxyTargetClass=true] noticeLogService: com.example.permit.notice.NoticeLogServiceImpl$$EnhancerBySpringCGLIB$$4ea93583
```

- `NoticeLogService` はインターフェースがあるので、既定では JDK プロキシ（`$Proxy`）。
- `NoticeArchive` はインターフェースがないので、既定でも CGLIB（`$$EnhancerBySpringCGLIB$$`）。
- `proxyTargetClass = true` にすると、`NoticeLogService` も CGLIB になる。

### 間違えやすい点

- **`mode = ASPECTJ` は、`@EnableTransactionManagement` を書き換えるだけでは動きません。** AspectJ のウィービング（コンパイル時かロード時に、クラスファイルにトランザクションの処理を織り込む）の設定が別に必要です [一次情報：Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)（"Consider using AspectJ mode ... if you expect self-invocations to be wrapped with transactions as well. In this case, there is no proxy in the first place."）。この資料では `ASPECTJ` は実測していません【未確認】。現場の `mode` も【未確認】です。
- **`proxyTargetClass = true` は、午前の `@EnableAspectJAutoProxy` で作るプロキシにも影響します。** 上の表の Javadoc のとおりです。どちらか一方だけ `true` にしたときに、実際にどの Bean がどちらのプロキシになるかは実測していません【未確認】。

### 確認問題

**Q1-1.** 既定の設定で、インターフェース `ApplicationService` を実装した `ApplicationServiceImpl` に `@Transactional` を付けました。デバッガで見える注入された Bean のクラス名は、どの形になりますか。

**Q1-2.** `@EnableTransactionManagement(proxyTargetClass = true)` にしたとき、影響を受けるのは `@Transactional` の Bean だけですか。

### 解答

**A1-1.** JDK プロキシなので、`jdk.proxy2.$Proxy数字` の形です（パッケージ名と番号は実測値で、仕様では決まっていません）。実装クラスの型では注入できません [実測：verify/11-16/transactional `TxProxyKindTest#既定ではインターフェースがあればJDKプロキシ_なければCGLIB`、午前の資料4節]。

**A1-2.** いいえ。プロキシが必要なすべての Spring 管理 Bean に影響すると Javadoc にあります（[EnableTransactionManagement#proxyTargetClass](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html#proxyTargetClass--)）。

---

## 2. ロールバックの規則

### 何のための仕組みか

`@Transactional` のメソッドが例外で終わったとき、ロールバックするかコミットするかは、**例外の種類**で決まります。どの例外でもロールバックされるわけではありません。

### 構文とルール

既定の規則 [一次情報：Data Access 1.4.3](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-rolling-back)：

- `RuntimeException`（とそのサブクラス）と `Error` → ロールバック
- 検査例外（`Exception` のサブクラスで `RuntimeException` でないもの）→ **ロールバックしない**（"Checked exceptions that are thrown from a transactional method do not result in rollback in the default configuration."）

ソースでは、この判定は1行です [ソース：v5.3.20 DefaultTransactionAttribute.java L187](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/transaction/interceptor/DefaultTransactionAttribute.java#L187)。

```java
return (ex instanceof RuntimeException || ex instanceof Error);
```

`rollbackFor` を指定すると、指定した例外でもロールバックします。指定した規則に合わなければ、上の既定の判定に戻ります [ソース：v5.3.20 RuleBasedTransactionAttribute.java L140-144](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/transaction/interceptor/RuleBasedTransactionAttribute.java#L140-L144)。

```java
@Transactional(rollbackFor = NoticeSendException.class)
public void recordThenFailCheckedWithRollbackFor(String receiptNo) throws NoticeSendException {
    jdbc.update(INSERT, receiptNo);
    throw new NoticeSendException("送信に失敗: " + receiptNo);
}
```

1行書いてから例外を投げるメソッドを3つ用意し、例外の後に DB に残った行を調べました [実測：verify/11-16/transactional `RollbackTest`]。

| 例外 | 設定 | 残った行 | トランザクションのログ |
|---|---|---|---|
| `IllegalStateException`（非検査） | なし | `[]` | `Initiating transaction rollback` |
| `NoticeSendException`（検査） | なし | **`[R-0002]`** | **`Initiating transaction commit`** |
| `NoticeSendException`（検査） | `rollbackFor = NoticeSendException.class` | `[]` | `Initiating transaction rollback` |

検査例外のときのログです（`DataSourceTransactionManager` の debug ログ。JUL の FINE で出したので、日本語ロケールでは「普通:」と表示されます）。

```text
普通: Creating new transaction with name [com.example.permit.notice.NoticeLogServiceImpl.recordThenFailChecked]: PROPAGATION_REQUIRED,ISOLATION_DEFAULT
普通: Acquired Connection [org.postgresql.jdbc.PgConnection@42cc13a0] for JDBC transaction
普通: Switching JDBC Connection [org.postgresql.jdbc.PgConnection@42cc13a0] to manual commit
普通: Initiating transaction commit
普通: Committing JDBC transaction on Connection [org.postgresql.jdbc.PgConnection@42cc13a0]
普通: Releasing JDBC Connection [org.postgresql.jdbc.PgConnection@42cc13a0] after transaction
```

（各行の末尾の日時は省きました。）例外が呼び出し側に届いているのに、**コミットされています**。

### 間違えやすい点

- **「例外が出たから、DB は元に戻っているはず」と思い込まない。** 検査例外では、エラーのログも出ずにコミットされます。上の実測のとおりです。業務の例外を検査例外で作っている場合は、`rollbackFor` を指定するか、非検査例外にします。
- **ロールバックの判定に使われるのは、`@Transactional` のメソッドから外に投げられた例外です**（トランザクションの仕組みは、呼び出し元へ伝わっていく**処理されなかった例外**を捕まえて判定する、と 1.4.3 にあります。"catches any unhandled Exception as it bubbles up the call stack" [一次情報：Data Access 1.4.3](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-rolling-back)）。メソッドの中で例外を `catch` して正常に戻したときの結果は、この資料では実測していません【未確認】。

### 確認問題

**Q2-1.** `@Transactional` のメソッドで、2行 `insert` した後に `throw new java.io.IOException("...")` しました。2行は DB に残りますか。

**Q2-2.** Q2-1 で行を残さないようにするには、どう書きますか。

### 解答

**A2-1.** 残ります。`IOException` は検査例外なので、既定ではロールバックされずコミットされます（[Data Access 1.4.3](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-rolling-back)、[DefaultTransactionAttribute.java L187](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/transaction/interceptor/DefaultTransactionAttribute.java#L187)）。実測は `NoticeSendException` で行いましたが、同じ規則です [実測：verify/11-16/transactional `RollbackTest#検査例外ではロールバックされずコミットされる`]。

**A2-2.** `@Transactional(rollbackFor = IOException.class)` にします [実測：verify/11-16/transactional `RollbackTest#rollbackForを指定すれば検査例外でもロールバックされる`]。

---

## 3. 「付けたのに効かない」典型例

### 何のための仕組みか

完了条件の「疑うポイント3つ」です。3つとも、**エラーも警告も出ずに**、トランザクションなしで動きます [一次情報：Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)（"transactions may be silently ignored: Your code might appear to "work" until you test a rollback scenario."）。そのため、「途中で失敗させて、行が残らないか」を確かめないと気づけません。

### 構文とルール

確かめ方として、メソッドの中で `TransactionSynchronizationManager.isActualTransactionActive()` を記録しています（`TxProbe`）。`tx=true` ならトランザクションの中、`tx=false` なら外です。

#### (1) 自己呼び出し

**根拠：** proxy モード（既定）では、プロキシを通って外から入ってきた呼び出しだけが割り込みの対象です。対象オブジェクトの中から自分の別のメソッドを呼んでも、呼ばれたメソッドに `@Transactional` があってもトランザクションになりません [一次情報：Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)（"In proxy mode (which is the default), only external method calls coming in through the proxy are intercepted. This means that self-invocation ... does not lead to an actual transaction at runtime"）。`@EnableTransactionManagement#mode` の Javadoc にも同じ説明があります（1節）。

```java
@Override
@Transactional
public void recordAllOrNothing(List<String> receiptNos) {
    for (String no : receiptNos) {
        if ("BAD".equals(no)) {
            throw new IllegalArgumentException("不正な受付番号: " + no);
        }
        jdbc.update(INSERT, no);
    }
}

@Override
public void importAll(List<String> receiptNos) {   // @Transactional なし
    this.recordAllOrNothing(receiptNos);           // 自分自身のメソッドを直接呼ぶ
}
```

`["R-000x", "BAD"]` を渡した結果です [実測：verify/11-16/transactional `RollbackTest#プロキシ経由なら途中で失敗すると全件取り消される`、`#自己呼び出しではトランザクションが始まらず途中までの行が残る`]。

| 呼び方 | 残った行 | `TxProbe` |
|---|---|---|
| `service.recordAllOrNothing(...)`（プロキシ経由） | `[]` | `recordAllOrNothing:tx=true` |
| `service.importAll(...)` → `this.recordAllOrNothing(...)` | **`[R-0005]`** | `importAll:tx=false, recordAllOrNothing:tx=false` |

自己呼び出しのときは、トランザクションのログ（`Creating new transaction ...`）も1行も出ていませんでした [実測：verify/11-16/transactional `log/mvn-test.log` の `----- importAll (self-invocation) -----` の区間]。「全件取り消し」のつもりのメソッドで、1件目だけが残っています。

#### (2) public でないメソッド

**根拠：** 標準の設定のトランザクションのプロキシでは、`@Transactional` は public のメソッドにだけ付けます。protected・private・パッケージプライベートのメソッドに付けても、**エラーは出ず、トランザクションの設定が効きません** [一次情報：Data Access 1.4.6 Method visibility and @Transactional](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations-method-visibility)（"If you do annotate protected, private, or package-visible methods with the @Transactional annotation, no error is raised, but the annotated method does not exhibit the configured transactional settings."）。

ソースでは、public でないメソッドのトランザクションの設定を `null`（設定なし）として返しています [ソース：v5.3.20 AbstractFallbackTransactionAttributeSource.java L166-169](https://github.com/spring-projects/spring-framework/blob/v5.3.20/spring-tx/src/main/java/org/springframework/transaction/interceptor/AbstractFallbackTransactionAttributeSource.java#L166-L169)。

```java
// Don't allow non-public methods, as configured.
if (allowPublicMethodsOnly() && !Modifier.isPublic(method.getModifiers())) {
    return null;
}
```

インターフェースのない `NoticeArchive`（CGLIB）に、public とパッケージプライベートの `@Transactional` メソッドを用意しました [実測：verify/11-16/transactional `NonPublicMethodTest`]。

| メソッド | 残った行 | `TxProbe` |
|---|---|---|
| `public void archiveThenFail(...)` | `[]` | `archiveThenFail:tx=true` |
| `void archiveThenFailPackagePrivate(...)`（パッケージプライベート） | **`[R-0012]`** | `archiveThenFailPackagePrivate:tx=false` |

午前の資料4節のとおり、CGLIB はパッケージプライベートのメソッドにも割り込めます。それでも、トランザクションの設定が「なし」と判定されるので効きません。

#### (3) トランザクションの設定が、別のコンテキストにある

**根拠：** `@EnableTransactionManagement` は、**自分が定義されたのと同じアプリケーションコンテキストの Bean**でだけ `@Transactional` を探します。DispatcherServlet の WebApplicationContext に置くと、Controller だけを調べ、Service は調べません [一次情報：Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)（"@EnableTransactionManagement and <tx:annotation-driven/> look for @Transactional only on beans in the same application context in which they are defined."）。

現場の構成では、これは 11/13 午後の「二重スキャン」で起きます。親（Root 相当）に `@EnableTransactionManagement` を置き、子（Servlet 相当）でも Service のパッケージをスキャンした場合を再現しました。11/13 の資料で【未確認】として残した項目です [実測：verify/11-16/transactional `HierarchyTxTest#子で二重にスキャンしたServiceにはトランザクションが掛からない`]。

```text
child-injected: com.example.permit.notice.NoticeLogServiceImpl, aopProxy=false
parent bean: jdk.proxy2.$Proxy25, aopProxy=true
child-injected: rows=[R-0021], childProbe=[recordThenFailUnchecked:tx=false]
parent: rows=[R-0021], parentProbe=[recordThenFailUnchecked:tx=true]
```

- 子の Bean（Controller の代わりの `ChildConsumer`）に注入されたのは、子が作った `NoticeLogServiceImpl` で、**プロキシではありません**。
- そのため、非検査例外でも行が残りました（`R-0021`）。
- 親の Bean（`$Proxy25`）を呼んだときは、ロールバックされ、`R-0022` は残っていません。

起動ログにはエラーも警告も出ません。気づく手がかりは、**注入された Service のクラス名が本物のクラス名のまま**になっていることです（1節）。

### 間違えやすい点

- **3つとも「`@Transactional` を付けた場所」は正しく見えます。** 付けた場所ではなく、「どこから呼ばれたか（自己呼び出し）」「メソッドの可視性」「どのコンテキストの Bean か」を確かめます。
- **2節の検査例外も、症状は同じ「ロールバックされない」です。** ただし、こちらはトランザクション自体は効いていて、コミットを選んだ結果です（ログに `Initiating transaction commit` が出る）。トランザクションのログが出ているかどうかで、3節の3つと区別できます。

| 症状「ロールバックされない」 | トランザクションのログ | `isActualTransactionActive()` |
|---|---|---|
| 検査例外（2節） | `Creating new transaction` と `Initiating transaction commit` が出る | `true` |
| 自己呼び出し・public でない・別のコンテキスト（3節） | 出ない | `false` |

### 確認問題

**Q3-1.** 「`@Transactional` を付けたのに効かない」ときに疑うポイントを3つ挙げ、それぞれの根拠となる一次情報を示してください。

**Q3-2.** 起動ログを見ても問題がないのに、ロールバックされません。注入された Service のクラス名は `com.example.permit.service.ApplicationServiceImpl` でした（パッケージ名は例）。何を疑いますか。

**Q3-3.** ロールバックされないので `DataSourceTransactionManager` の debug ログを出したところ、`Initiating transaction commit` が出ていました。3節の3つのどれかですか。

### 解答

**A3-1.**

1. 自己呼び出し：proxy モードでは外からプロキシを通った呼び出ししか割り込めない（[Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)、[EnableTransactionManagement#mode](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html#mode--)）。
2. public でないメソッド：エラーは出ずにトランザクションの設定が効かない（[Data Access 1.4.6 Method visibility and @Transactional](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations-method-visibility)）。
3. 別のコンテキスト：`@EnableTransactionManagement` は同じコンテキストの Bean しか調べない（[Data Access 1.4.6](https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html#transaction-declarative-annotations)）。

3つとも、この環境で行が残ることを確かめました [実測：verify/11-16/transactional `RollbackTest`、`NonPublicMethodTest`、`HierarchyTxTest`]。検査例外（2節）を挙げても誤りではありませんが、こちらはトランザクションは効いていてコミットされる、という違いがあります。

**A3-2.** プロキシになっていない（本物のクラス名のまま）ので、その Bean には `@Transactional` のプロキシが掛かっていません。現場の構成では、まず二重スキャン（Servlet 側の設定クラスが Service のパッケージもスキャンしている）を疑います。11/13 午後の資料4節の手順で、どのコンテキストの Bean かを図にして確かめます [実測：verify/11-16/transactional `HierarchyTxTest`]。

**A3-3.** いいえ。トランザクションは始まっていて、コミットが選ばれています。2節の検査例外（`rollbackFor` の指定漏れ）を疑います [実測：verify/11-16/transactional `RollbackTest#検査例外ではロールバックされずコミットされる`]。

---

## 実測した環境

| 項目 | バージョン |
|---|---|
| JDK | Temurin 17.0.20.1 |
| Maven | 3.10.0（maven-compiler-plugin 3.16.0、maven-surefire-plugin 3.6.1） |
| Spring Framework | 5.3.20（`spring-framework-bom`。`spring-context`、`spring-jdbc`） |
| PostgreSQL JDBC | `org.postgresql:postgresql` 42.7.14 |
| DB | PostgreSQL 14.2（Docker の `postgres:14.2`、コンテナ名 `study-postgres`、`127.0.0.1:55432`） |
| JUnit | 5.10.2（`junit-bom`） |
| OS | Windows 11 |
| 実測日 | 2026-11-24 |

`study-postgres` の作り方、実行のしかた、ログは `verify/11-16/transactional/README.md` にあります。パスワードはリポジトリの外に置き、環境変数で渡しています。

## 【未確認】の一覧

| 事項 | 理由 | 確かめ方 |
|---|---|---|
| 書籍が Boot を使っているか | 書籍の本文を確認していない | 書籍の該当章を読む（11/13 から継続） |
| `mode = AdviceMode.ASPECTJ` の動作 | ウィービングの設定が必要で、実測していない | AspectJ のロード時ウィービングを設定して試す。現場で使っているかを先に確認する |
| 現場の `@EnableTransactionManagement` の `mode`・`proxyTargetClass` | 現場の情報がない | 現場の設定クラスを見る |
| `@EnableTransactionManagement` と `@EnableAspectJAutoProxy` で `proxyTargetClass` が違うときの結果 | 実測していない | 片方だけ `true` にして、Bean のクラス名を見る |
| `@Transactional` のメソッドの中で例外を `catch` したときの結果 | 実測していない | 例外を `catch` して正常に戻るメソッドを作り、行が残るかを見る |
| 現場で使っている PostgreSQL JDBC ドライバの版 | 現場の情報がない | 現場の `pom.xml` を見る |

## 参照した一次情報

- Spring Framework 5.3 リファレンス Data Access（1.4.3、1.4.6、1.4.6 Method visibility and @Transactional）
  - https://docs.spring.io/spring-framework/docs/5.3.x/reference/html/data-access.html
- Spring Framework 5.3 Javadoc：[EnableTransactionManagement](https://docs.spring.io/spring-framework/docs/5.3.x/javadoc-api/org/springframework/transaction/annotation/EnableTransactionManagement.html)
- Spring Framework 5.3.20 ソース（GitHub `v5.3.20` タグ）：`DefaultTransactionAttribute`、`RuleBasedTransactionAttribute`、`AbstractFallbackTransactionAttributeSource`
  - https://github.com/spring-projects/spring-framework/tree/v5.3.20
- Spring Boot 3.2.0 ソース（書籍との違いの節のみ）：`TransactionAutoConfiguration`
  - https://github.com/spring-projects/spring-boot/tree/v3.2.0
