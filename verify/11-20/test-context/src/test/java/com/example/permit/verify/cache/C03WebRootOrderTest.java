package com.example.permit.verify.cache;

import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** C01 と同じ2つのクラスを、逆の順番で書く。 */
@SpringJUnitWebConfig({ WebConfig.class, RootConfig.class })
class C03WebRootOrderTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
