package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** Jackson の有無に関係しない確認。 */
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class MappingTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    }

    @Test
    void 存在しないパスは404() throws Exception {
        Show.print("GET /no-such", mvc.perform(get("/no-such")).andExpect(status().isNotFound()).andReturn());
    }

    @Test
    void 許可されていないメソッドは405とAllowヘッダー() throws Exception {
        var r = Show.print("DELETE /review-schedules/1", mvc.perform(delete("/review-schedules/1"))
                .andExpect(status().isMethodNotAllowed())
                .andReturn());
        org.junit.jupiter.api.Assertions.assertNotNull(r.getResponse().getHeader("Allow"));
    }

    @Test
    void ControllerでResponseBodyを付け忘れると戻り値はビュー名になる() throws Exception {
        var r = Show.print("GET /legacy/count", mvc.perform(get("/legacy/count")).andReturn());
        org.junit.jupiter.api.Assertions.assertEquals("count=3", r.getResponse().getForwardedUrl());
    }

    @Test
    void ResponseBodyを付ければ戻り値が本文になる() throws Exception {
        var r = Show.print("GET /legacy/count-body", mvc.perform(get("/legacy/count-body"))
                .andExpect(status().isOk())
                .andReturn());
        org.junit.jupiter.api.Assertions.assertEquals("count=3", r.getResponse().getContentAsString());
    }

    @Test
    void 日本語の文字列はISO_8859_1で書かれる() throws Exception {
        var r = Show.print("GET /legacy/count-ja", mvc.perform(get("/legacy/count-ja")).andExpect(status().isOk()).andReturn());
        byte[] bytes = r.getResponse().getContentAsByteArray();
        StringBuilder hex = new StringBuilder();
        for (byte x : bytes) {
            hex.append(String.format("%02x ", x));
        }
        System.out.println("[GET /legacy/count-ja] bytes=" + hex.toString().trim());
        org.junit.jupiter.api.Assertions.assertEquals("?=3", new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1).replace("??", "?"));
    }
}
