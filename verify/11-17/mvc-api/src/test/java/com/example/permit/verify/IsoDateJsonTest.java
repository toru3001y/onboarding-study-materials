package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;

@EnabledIf("com.example.permit.verify.Classpath#jacksonWithJsr310")
@SpringJUnitWebConfig(classes = { RootConfig.class, IsoDateWebConfig.class })
class IsoDateJsonTest {

    @Test
    void WRITE_DATES_AS_TIMESTAMPSを無効にすると文字列で出る(WebApplicationContext wac) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        Show.print("POST valid (IsoDateWebConfig)", mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).content(JsonTest.VALID))
                .andExpect(status().isCreated())
                .andReturn());
        String body = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/review-schedules/1"))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.junit.jupiter.api.Assertions.assertTrue(body.contains("\"reviewDate\":\"2026-11-20\""), body);
    }
}
