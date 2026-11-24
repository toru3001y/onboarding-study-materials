package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;

/** @SpringJUnitConfig（@WebAppConfiguration なし）で RootConfig だけ。 */
@SpringJUnitConfig(RootConfig.class)
class C04NonWebRootTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
