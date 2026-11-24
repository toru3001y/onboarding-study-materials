package com.example.permit.verify.cache;

import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** C01 と同じ設定クラスに、@DirtiesContext を付ける（既定はクラスの後に捨てる）。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
@DirtiesContext
class C08DirtiesTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
