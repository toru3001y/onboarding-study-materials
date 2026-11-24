package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** 設定クラス {RootConfig, WebConfig}。最初なので新しく作る。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
class C01RootWebATest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
