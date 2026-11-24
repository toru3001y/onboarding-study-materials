package com.example.permit.verify.cache;

import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** C01 と同じ設定クラスに、@TestPropertySource を足す。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
@TestPropertySource(properties = "review.limit=3")
class C07PropertyTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
