package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** 例外の種類ごとに、どのハンドラーが拾うか。 */
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class ExceptionHandlingTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        mvc = Mvc.build(wac);
    }

    private static String body(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void 業務例外はScheduleAdviceが409にする() throws Exception {
        var r = Show.print("GET /demo/unavailable", mvc.perform(get("/demo/unavailable")).andReturn());
        Mvc.printCalls("GET /demo/unavailable");
        assertEquals(409, r.getResponse().getStatus());
        assertTrue(body(r).contains("REVIEWER_UNAVAILABLE"));
    }

    @Test
    void 別の例外に包まれた業務例外() throws Exception {
        var r = Show.print("GET /demo/wrapped", mvc.perform(get("/demo/wrapped")).andReturn());
        Mvc.printCalls("GET /demo/wrapped");
    }

    @Test
    void 想定外の例外はGlobalAdviceが500にする() throws Exception {
        var r = Show.print("GET /demo/unexpected", mvc.perform(get("/demo/unexpected")).andReturn());
        Mvc.printCalls("GET /demo/unexpected");
        assertEquals(500, r.getResponse().getStatus());
        assertTrue(body(r).contains("UNEXPECTED"));
    }

    @Test
    void Controllerの中のExceptionHandlerがアドバイスより先() throws Exception {
        var r = Show.print("GET /local/unavailable", mvc.perform(get("/local/unavailable")).andReturn());
        Mvc.printCalls("GET /local/unavailable");
        assertTrue(body(r).contains("LocalHandlerController"));
    }

    @Test
    void 入力エラーはResponseEntityExceptionHandlerの上書きでJSONになる() throws Exception {
        var r = Show.print("POST invalid", mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"receiptNo\":\"X-1\",\"reviewDate\":null,\"reviewer\":\"\"}")).andReturn());
        Mvc.printCalls("POST invalid");
        assertEquals(400, r.getResponse().getStatus());
    }

    @Test
    void 型変換の失敗はResponseEntityExceptionHandlerが拾う() throws Exception {
        Show.print("GET /review-schedules/abc", mvc.perform(get("/review-schedules/abc")).andReturn());
        Mvc.printCalls("GET /review-schedules/abc");
    }

    @Test
    void 壊れたJSONもResponseEntityExceptionHandlerが拾う() throws Exception {
        Show.print("POST broken json", mvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"receiptNo\":")).andReturn());
        Mvc.printCalls("POST broken json");
    }

    @Test
    void マッピングがないときはアドバイスを通らない() throws Exception {
        Show.print("GET /no-such", mvc.perform(get("/no-such")).andReturn());
        Mvc.printCalls("GET /no-such");
    }

    @Test
    void basePackagesの外ではResponseStatusが効く() throws Exception {
        Show.print("GET /plain/locked", mvc.perform(get("/plain/locked")).andReturn());
        Mvc.printCalls("GET /plain/locked");
    }

    @Test
    void basePackagesの外の想定外の例外はどのリゾルバーも拾わない() {
        Exception ex = assertThrows(Exception.class, () -> mvc.perform(get("/plain/unexpected")));
        System.out.println("[GET /plain/unexpected] thrown=" + ex.getClass().getName() + " cause="
                + (ex.getCause() == null ? null : ex.getCause().getClass().getName()));
        Mvc.printCalls("GET /plain/unexpected");
    }

    @Test
    void InterceptorのpreHandleで投げた例外() throws Exception {
        Show.print("GET /demo/ok X-Fail: pre", mvc.perform(get("/demo/ok").header("X-Fail", "pre")).andReturn());
        Mvc.printCalls("GET /demo/ok X-Fail: pre");
    }

    @Test
    void Filterで投げた例外はSpringの例外処理を通らない() {
        Exception ex = assertThrows(Exception.class, () -> mvc.perform(get("/demo/filter-error")));
        System.out.println("[GET /demo/filter-error] thrown=" + ex.getClass().getName() + ": " + ex.getMessage());
        Mvc.printCalls("GET /demo/filter-error");
    }
}
