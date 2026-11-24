package com.example.permit.verify.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.util.NestedServletException;

import com.fasterxml.jackson.databind.SerializationFeature;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.schedule.service.ReviewScheduleService;
import com.example.permit.schedule.web.ReviewScheduleController;
import com.example.permit.schedule.web.ScheduleAdvice;
import com.example.permit.trace.TraceInterceptor;
import com.example.permit.verify.Requests;
import com.example.permit.verify.Show;

/**
 * standaloneSetup：Controller を new して渡す。Spring の設定クラス（WebConfig）は読まない。
 * Spring のコンテキストを使わないので、@SpringJUnitConfig も付けない。
 */
class StandaloneSetupTest {

    private ReviewScheduleService service;
    private ReviewScheduleController controller;

    @BeforeEach
    void setUp() {
        service = mock(ReviewScheduleService.class);
        controller = new ReviewScheduleController(service);
        when(service.find(1L)).thenReturn(Optional.of(new ReviewSchedule(1L, "R-0001", LocalDate.of(2026, 11, 20), "sato")));
        when(service.register(any())).thenThrow(new ReviewerUnavailableException("tanaka"));
    }

    // ---- Controller だけを渡したとき ----

    @Test
    void 正常系_WebConfigのInterceptorと日付の設定は効かない() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var r = mvc.perform(get("/review-schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receiptNo").value("R-0001"))
                .andExpect(jsonPath("$.reviewDate[0]").value(2026))
                .andExpect(header().doesNotExist("X-Trace"))
                .andReturn();
        Show.print("standalone GET", r);
    }

    @Test
    void 入力エラー_アドバイスを渡さないと400だが本文は空() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var r = mvc.perform(Requests.invalidRegister())
                .andExpect(status().isBadRequest())
                .andExpect(content().string(""))
                .andReturn();
        Show.print("standalone 入力エラー", r);
        assertInstanceOf(MethodArgumentNotValidException.class, r.getResolvedException());
    }

    @Test
    void 業務例外_アドバイスを渡さないと誰も拾わずperformが例外を投げる() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var thrown = assertThrows(NestedServletException.class, () -> mvc.perform(Requests.validRegister("tanaka")));
        System.out.println("[standalone 業務例外] perform が投げた例外=" + thrown.getClass().getSimpleName()
                + ", cause=" + thrown.getCause().getClass().getSimpleName());
        assertInstanceOf(ReviewerUnavailableException.class, thrown.getCause());
    }

    // ---- setControllerAdvice などで足したとき ----

    @Test
    void 入力エラー_setControllerAdviceで渡すとアドバイスのJSONになる() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new ScheduleAdvice()).build();
        var r = mvc.perform(Requests.invalidRegister())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[0].field").value("receiptNo"))
                .andReturn();
        Show.print("standalone+advice 入力エラー", r);
    }

    @Test
    void 業務例外_setControllerAdviceで渡すと409() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new ScheduleAdvice()).build();
        var r = mvc.perform(Requests.validRegister("tanaka"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEWER_UNAVAILABLE"))
                .andExpect(jsonPath("$.reviewer").value("tanaka"))
                .andReturn();
        Show.print("standalone+advice 業務例外", r);
    }

    @Test
    void Interceptorと日付の設定も_自分で足せば効く() throws Exception {
        MappingJackson2HttpMessageConverter jackson = new MappingJackson2HttpMessageConverter(
                Jackson2ObjectMapperBuilder.json().featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(new TraceInterceptor())
                .setMessageConverters(jackson)
                .build();
        var r = mvc.perform(get("/review-schedules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewDate").value("2026-11-20"))
                .andExpect(header().string("X-Trace", "interceptor"))
                .andReturn();
        Show.print("standalone+interceptor+converter GET", r);
        assertEquals("interceptor", r.getResponse().getHeader("X-Trace"));
    }
}
