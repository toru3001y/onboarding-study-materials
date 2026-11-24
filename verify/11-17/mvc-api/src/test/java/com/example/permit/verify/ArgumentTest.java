package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

@EnabledIf("com.example.permit.verify.Classpath#jacksonWithJsr310")
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ArgumentTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext wac) throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        for (String body : new String[] {
                "{\"receiptNo\":\"R-0001\",\"reviewDate\":\"2026-11-20\",\"reviewer\":\"sato\"}",
                "{\"receiptNo\":\"R-0002\",\"reviewDate\":\"2026-11-20\",\"reviewer\":\"suzuki\"}",
                "{\"receiptNo\":\"R-0003\",\"reviewDate\":\"2026-11-27\",\"reviewer\":\"sato\"}" }) {
            mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated());
        }
    }

    /** 応答の JSON に含まれる "receiptNo" の数（Jackson を外したプロファイルでもクラスを読み込めるよう、Jackson の型は使わない）。 */
    private static int count(org.springframework.test.web.servlet.MvcResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8).split("\"receiptNo\"", -1).length - 1;
    }

    @Test
    void PathVariableで受け取る() throws Exception {
        var r1 = Show.print("GET /review-schedules/1", mvc.perform(get("/review-schedules/1"))
                .andExpect(status().isOk()).andReturn());
        org.junit.jupiter.api.Assertions.assertTrue(r1.getResponse().getContentAsString(StandardCharsets.UTF_8).contains("\"receiptNo\":\"R-0001\""));
    }

    @Test
    void 見つからなければResponseEntityで404() throws Exception {
        Show.print("GET /review-schedules/999", mvc.perform(get("/review-schedules/999"))
                .andExpect(status().isNotFound()).andReturn());
    }

    @Test
    void PathVariableの型変換に失敗すると400() throws Exception {
        var r = Show.print("GET /review-schedules/abc", mvc.perform(get("/review-schedules/abc"))
                .andExpect(status().isBadRequest()).andReturn());
        org.junit.jupiter.api.Assertions.assertInstanceOf(MethodArgumentTypeMismatchException.class, r.getResolvedException());
    }

    @Test
    void RequestParamで受け取る_任意の引数と既定値() throws Exception {
        var a = Show.print("GET ?date=2026-11-20", mvc.perform(get("/review-schedules").param("date", "2026-11-20"))
                .andExpect(status().isOk()).andReturn());
        org.junit.jupiter.api.Assertions.assertEquals(2, count(a));
        var b = Show.print("GET ?date=2026-11-20&reviewer=sato", mvc.perform(get("/review-schedules")
                .param("date", "2026-11-20").param("reviewer", "sato"))
                .andExpect(status().isOk()).andReturn());
        org.junit.jupiter.api.Assertions.assertEquals(1, count(b));
        var c = Show.print("GET ?date=2026-11-20&limit=1", mvc.perform(get("/review-schedules")
                .param("date", "2026-11-20").param("limit", "1"))
                .andExpect(status().isOk()).andReturn());
        org.junit.jupiter.api.Assertions.assertEquals(1, count(c));
    }

    @Test
    void 必須のRequestParamがないと400() throws Exception {
        var r = Show.print("GET /review-schedules (no date)", mvc.perform(get("/review-schedules"))
                .andExpect(status().isBadRequest()).andReturn());
        org.junit.jupiter.api.Assertions.assertInstanceOf(MissingServletRequestParameterException.class, r.getResolvedException());
    }

    @Test
    void 日付の形式が違うと400() throws Exception {
        var r = Show.print("GET ?date=2026/11/20", mvc.perform(get("/review-schedules").param("date", "2026/11/20"))
                .andExpect(status().isBadRequest()).andReturn());
        org.junit.jupiter.api.Assertions.assertInstanceOf(MethodArgumentTypeMismatchException.class, r.getResolvedException());
    }

    @Test
    void DateTimeFormatなしのLocalDate() throws Exception {
        Show.print("GET /plain-date?date=2026-11-20", mvc.perform(get("/review-schedules/plain-date").param("date", "2026-11-20")).andReturn());
        Show.print("GET /plain-date?date=2026/11/20", mvc.perform(get("/review-schedules/plain-date").param("date", "2026/11/20")).andReturn());
        Show.print("GET /plain-date?date=26/11/20", mvc.perform(get("/review-schedules/plain-date").param("date", "26/11/20")).andReturn());
        Show.print("GET /plain-date?date=11/20/26", mvc.perform(get("/review-schedules/plain-date").param("date", "11/20/26")).andReturn());
        Show.print("GET /plain-date?date=2026/11/20 (locale ja_JP)", mvc.perform(get("/review-schedules/plain-date")
                .param("date", "2026/11/20").locale(java.util.Locale.JAPAN)).andReturn());
        Show.print("GET /plain-date?date=11/20/26 (locale ja_JP)", mvc.perform(get("/review-schedules/plain-date")
                .param("date", "11/20/26").locale(java.util.Locale.JAPAN)).andReturn());
    }
}
