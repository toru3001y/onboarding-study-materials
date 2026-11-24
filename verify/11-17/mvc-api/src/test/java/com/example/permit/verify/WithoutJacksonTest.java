package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** -P no-jackson のときだけ動く。 */
@EnabledIf("com.example.permit.verify.Classpath#noJackson")
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class WithoutJacksonTest {

    @Test
    void Jacksonがないときの応答(WebApplicationContext wac) throws Exception {
        for (HttpMessageConverter<?> c : wac.getBean(RequestMappingHandlerAdapter.class).getMessageConverters()) {
            System.out.println("[converters (no jackson)] " + c.getClass().getName());
        }
        var mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        Show.print("POST json (no jackson)", mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).content(JsonTest.VALID)).andReturn());
        Show.print("GET ?date=2026-11-20 (no jackson)", mvc.perform(get("/review-schedules").param("date", "2026-11-20")).andReturn());
    }
}
