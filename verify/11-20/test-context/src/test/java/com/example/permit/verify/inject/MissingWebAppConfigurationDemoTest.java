package com.example.permit.verify.inject;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/**
 * 失敗を見せるテスト（-Pfailure-demo で動かす）。
 * @EnableWebMvc の WebConfig を、@SpringJUnitWebConfig ではなく @SpringJUnitConfig で読むとどうなるか。
 */
@Tag("failure-demo")
@SpringJUnitConfig({ RootConfig.class, WebConfig.class })
class MissingWebAppConfigurationDemoTest {

    @Test
    void WebAppConfigurationを付けずにWebConfigを読む(ApplicationContext ctx) {
        System.out.println("[failure-demo] コンテキストができた: " + ctx.getClass().getSimpleName());
    }
}
