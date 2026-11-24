package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** Filter・Interceptor・Controller・例外ハンドラーが呼ばれる順番。 */
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class CallOrderTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        mvc = Mvc.build(wac);
    }

    @Test
    void 正常に終わったとき() throws Exception {
        var r = Show.print("GET /demo/ok", mvc.perform(get("/demo/ok")).andReturn());
        Mvc.printCalls("GET /demo/ok");
        System.out.println("[GET /demo/ok] X-Post-Handle=" + r.getResponse().getHeader("X-Post-Handle"));
    }

    @Test
    void 例外をアドバイスが処理したとき() throws Exception {
        mvc.perform(get("/demo/unavailable"));
        Mvc.printCalls("GET /demo/unavailable");
    }

    @Test
    void 例外をどのリゾルバーも処理しなかったとき() {
        try {
            mvc.perform(get("/plain/unexpected"));
        }
        catch (Exception expected) {
            // ExceptionHandlingTest で確かめている
        }
        Mvc.printCalls("GET /plain/unexpected");
    }

    @Test
    void preHandleがfalseを返したとき() throws Exception {
        Show.print("GET /demo/ok X-Stop: true", mvc.perform(get("/demo/ok").header("X-Stop", "true")).andReturn());
        Mvc.printCalls("GET /demo/ok X-Stop: true");
    }

    /** 午後の資料用：MockMvc で Controller までに通るメソッド（[stack:controller] の行）。Tomcat の場合と比べる。 */
    @Test
    void MockMvcでのスタックトレース() throws Exception {
        mvc.perform(get("/demo/trace"));
        Mvc.printCalls("GET /demo/trace");
    }

    @Test
    void ResponseStatusの例外をResponseStatusExceptionResolverが処理したとき() throws Exception {
        mvc.perform(get("/plain/locked"));
        Mvc.printCalls("GET /plain/locked");
    }
}
