package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;

/** C04 と同じ RootConfig だけを、@SpringJUnitWebConfig で。 */
@SpringJUnitWebConfig(RootConfig.class)
class C05WebRootOnlyTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
