package com.example.permit.verify.mvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.WebConfig;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.schedule.service.ReviewScheduleService;
import com.example.permit.verify.MockServiceConfig;
import com.example.permit.verify.Requests;
import com.example.permit.verify.Show;

/**
 * webAppContextSetup：WebConfig ごと起動したコンテキストを渡す。
 * Service は、RootConfig の代わりに MockServiceConfig でモックにした。
 */
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class WebAppContextSetupTest {

    private final MockMvc mvc;
    private final ReviewScheduleService service;

    /** テストクラスのコンストラクタは、@Autowired を付けないと Spring が引数を解決しない（InjectionStylesTest・failure-demo）。 */
    @Autowired
    WebAppContextSetupTest(WebApplicationContext wac, ReviewScheduleService service) {
        this.mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        this.service = service;
    }

    @BeforeEach
    void stub() {
        when(service.find(1L)).thenReturn(Optional.of(new ReviewSchedule(1L, "R-0001", LocalDate.of(2026, 11, 20), "sato")));
        when(service.register(any())).thenThrow(new ReviewerUnavailableException("tanaka"));
    }

    /** モックはコンテキストの Bean なので、キャッシュされて次のテストクラスにも渡る。毎回戻す（mock パッケージの実測）。 */
    @AfterEach
    void resetMock() {
        reset(service);
    }

    @Test
    void 正常系_WebConfigのInterceptorと日付の設定が効く() throws Exception {
        var r = mvc.perform(get("/review-schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receiptNo").value("R-0001"))
                .andExpect(jsonPath("$.reviewDate").value("2026-11-20"))
                .andExpect(header().string("X-Trace", "interceptor"))
                .andReturn();
        Show.print("webAppContext GET", r);
    }

    @Test
    void 入力エラー_アドバイスが自動で見つかり400のJSON() throws Exception {
        var r = mvc.perform(Requests.invalidRegister())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[0].field").value("receiptNo"))
                .andExpect(jsonPath("$.errors[0].code").value("Pattern"))
                .andExpect(jsonPath("$.errors[1].field").value("reviewDate"))
                .andExpect(jsonPath("$.errors[2].field").value("reviewer"))
                .andReturn();
        Show.print("webAppContext 入力エラー", r);
        // 入力エラーのときは、Service まで届かない
        verify(service, never()).register(any());
    }

    @Test
    void 業務例外_アドバイスが409のJSONにする() throws Exception {
        var r = mvc.perform(Requests.validRegister("tanaka"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEWER_UNAVAILABLE"))
                .andExpect(jsonPath("$.reviewer").value("tanaka"))
                .andReturn();
        Show.print("webAppContext 業務例外", r);
    }

    @Test
    void 見つからないとき_スタブしていないidは404() throws Exception {
        // スタブしていない find(2) は、Mockito の既定で Optional.empty() を返す
        var r = mvc.perform(get("/review-schedules/2")).andExpect(status().isNotFound()).andReturn();
        Show.print("webAppContext GET 2", r);
    }
}
