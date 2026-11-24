package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** アドバイスが複数あるとき、順番が先のアドバイスに「合う」ハンドラーがあれば、そちらが使われるか。 */
@SpringJUnitWebConfig(classes = { RootConfig.class, AdviceOrderTest.EagerConfig.class })
class AdviceOrderTest {

    @Configuration
    @Import({ WebConfig.class, EagerCatchAllAdvice.class })
    static class EagerConfig {
    }

    @Test
    void 先の順番のアドバイスのExceptionが業務例外の専用ハンドラーより優先される(WebApplicationContext wac) throws Exception {
        var mvc = Mvc.build(wac);
        var r = Show.print("GET /demo/unavailable (EagerCatchAllAdvice @Order(0))", mvc.perform(get("/demo/unavailable")).andReturn());
        Mvc.printCalls("GET /demo/unavailable (EagerCatchAllAdvice @Order(0))");
        assertTrue(r.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("EagerCatchAllAdvice"));
    }
}
