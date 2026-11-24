package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

@EnabledIf("com.example.permit.verify.Classpath#jacksonWithJsr310")
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class JsonTest {

    static final String VALID = "{\"receiptNo\":\"R-0001\",\"reviewDate\":\"2026-11-20\",\"reviewer\":\"sato\"}";

    private MockMvc mvc;
    private WebApplicationContext wac;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        this.wac = wac;
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    }

    @Test
    void 登録されたメッセージコンバーター() {
        for (HttpMessageConverter<?> c : wac.getBean(RequestMappingHandlerAdapter.class).getMessageConverters()) {
            System.out.println("[converters] " + c.getClass().getName());
        }
    }

    @Test
    void 登録すると201とLocation_LocalDateは既定では配列で出る() throws Exception {
        var r = Show.print("POST valid", mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andReturn());
        org.junit.jupiter.api.Assertions.assertEquals("/review-schedules/1", r.getResponse().getHeader("Location"));
    }

    @Test
    void 日本語を含むJSONはUTF_8で書かれる() throws Exception {
        String body = VALID.replace("sato", "佐藤");
        var r = Show.print("POST reviewer=佐藤", mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).characterEncoding("UTF-8").content(body))
                .andExpect(status().isCreated()).andReturn());
        byte[] bytes = r.getResponse().getContentAsByteArray();
        String text = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        int i = text.indexOf("\"reviewer\":\"") + "\"reviewer\":\"".length();
        StringBuilder hex = new StringBuilder();
        for (byte x : text.substring(i, i + 2).getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            hex.append(String.format("%02x ", x));
        }
        System.out.println("[POST reviewer=佐藤] reviewer bytes=" + hex.toString().trim());
        org.junit.jupiter.api.Assertions.assertTrue(text.contains("\"reviewer\":\"佐藤\""), text);
    }

    @Test
    void 壊れたJSONは400() throws Exception {
        Show.print("POST broken json", mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"receiptNo\":\"R-0001\","))
                .andExpect(status().isBadRequest()).andReturn());
    }

    @Test
    void 日付の形式が違うJSONは400() throws Exception {
        Show.print("POST reviewDate=2026/11/20", mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content(VALID.replace("2026-11-20", "2026/11/20")))
                .andExpect(status().isBadRequest()).andReturn());
    }

    @Test
    void ContentTypeがJSONでなければ415() throws Exception {
        Show.print("POST text/plain", mvc.perform(post("/review-schedules").contentType(MediaType.TEXT_PLAIN).content(VALID))
                .andExpect(status().isUnsupportedMediaType()).andReturn());
    }

    @Test
    void 返せない形式をAcceptで求めると406() throws Exception {
        mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON).content(VALID));
        Show.print("GET Accept: application/xml", mvc.perform(get("/review-schedules/1").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable()).andReturn());
    }
}
