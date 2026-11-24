package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class CorsAndEncodingTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        mvc = Mvc.build(wac);
    }

    private static void cors(String label, MvcResult r) {
        System.out.println("[" + label + "] Access-Control-Allow-Origin=" + r.getResponse().getHeader("Access-Control-Allow-Origin")
                + ", Access-Control-Allow-Methods=" + r.getResponse().getHeader("Access-Control-Allow-Methods")
                + ", Vary=" + r.getResponse().getHeaders("Vary"));
    }

    @Test
    void 許可したオリジンからのプリフライト() throws Exception {
        String label = "OPTIONS /review-schedules/1 Origin: http://localhost:8081";
        var r = Show.print(label, mvc.perform(options("/review-schedules/1")
                .header("Origin", "http://localhost:8081").header("Access-Control-Request-Method", "GET")).andReturn());
        cors(label, r);
        Mvc.printCalls(label);
    }

    @Test
    void 許可していないオリジンからのプリフライト() throws Exception {
        String label = "OPTIONS /review-schedules/1 Origin: http://evil.example";
        var r = Show.print(label, mvc.perform(options("/review-schedules/1")
                .header("Origin", "http://evil.example").header("Access-Control-Request-Method", "GET")).andReturn());
        cors(label, r);
        Mvc.printCalls(label);
    }

    @Test
    void 許可していないメソッドのプリフライト() throws Exception {
        String label = "OPTIONS /review-schedules/1 Origin: http://localhost:8081 Method: DELETE";
        var r = Show.print(label, mvc.perform(options("/review-schedules/1")
                .header("Origin", "http://localhost:8081").header("Access-Control-Request-Method", "DELETE")).andReturn());
        cors(label, r);
        Mvc.printCalls(label);
    }

    @Test
    void 許可していないオリジンからの実際のリクエスト() throws Exception {
        String label = "GET /review-schedules/1 Origin: http://evil.example";
        var r = Show.print(label, mvc.perform(get("/review-schedules/1").header("Origin", "http://evil.example")).andReturn());
        cors(label, r);
        Mvc.printCalls(label);
    }

    @Test
    void CORSの設定がないパスへのOrigin付きリクエスト() throws Exception {
        String label = "GET /demo/ok Origin: http://localhost:8081";
        var r = Show.print(label, mvc.perform(get("/demo/ok").header("Origin", "http://localhost:8081")).andReturn());
        cors(label, r);
        Mvc.printCalls(label);
    }

    private void bytes(String path) throws Exception {
        String label = "GET " + path + " (CharacterEncodingFilter)";
        var r = Show.print(label, mvc.perform(get(path)).andReturn());
        StringBuilder hex = new StringBuilder();
        for (byte x : r.getResponse().getContentAsByteArray()) {
            hex.append(String.format("%02x ", x));
        }
        System.out.println("[" + label + "] bytes=" + hex.toString().trim()
                + ", characterEncoding=" + r.getResponse().getCharacterEncoding());
    }

    @Test
    void CharacterEncodingFilterを入れたときの日本語の文字列() throws Exception {
        bytes("/legacy/count-ja");
    }

    @Test
    void producesでcharsetを指定したときの日本語の文字列() throws Exception {
        bytes("/legacy/count-ja-utf8");
    }
}
