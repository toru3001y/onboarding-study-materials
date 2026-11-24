package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** C08 の後に、C01 と同じ設定クラスで。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
class C09AfterDirtiesTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
