package com.example.permit.verify.cache;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

/** 親クラス（AbstractRootWebTest）の設定を継承するだけ。C09 と同じキーになるか。 */
class C12InheritedTest extends AbstractRootWebTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
