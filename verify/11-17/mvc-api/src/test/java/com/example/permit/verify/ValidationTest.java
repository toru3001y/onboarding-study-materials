package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

@EnabledIf("com.example.permit.verify.Classpath#jacksonWithJsr310")
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ValidationTest {

    static final String INVALID = "{\"receiptNo\":\"X-1\",\"reviewDate\":null,\"reviewer\":\"\"}";

    private MockMvc mvc;
    private WebApplicationContext wac;

    @BeforeEach
    void setUp(WebApplicationContext wac) {
        this.wac = wac;
        mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    }

    @Test
    void 登録されたValidator() {
        Object validator = wac.getBean("mvcValidator");
        System.out.println("[mvcValidator] " + validator.getClass().getName());
    }

    @Test
    void 入力エラーは400でMethodArgumentNotValidException() throws Exception {
        var r = Show.print("POST invalid", mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).content(INVALID))
                .andExpect(status().isBadRequest()).andReturn());
        var ex = assertInstanceOf(MethodArgumentNotValidException.class, r.getResolvedException());
        ex.getBindingResult().getFieldErrors().stream()
                .sorted((a, b) -> (a.getField() + a.getCode()).compareTo(b.getField() + b.getCode()))
                .forEach((FieldError e) -> System.out.println("[field error] " + e.getField() + " " + e.getCode()
                        + " rejected=" + e.getRejectedValue() + " message=" + e.getDefaultMessage()));
    }

    @Test
    void Validを付け忘れると入力チェックされずに登録される() throws Exception {
        Show.print("POST invalid without @Valid", mvc.perform(post("/review-schedules/without-valid")
                .contentType(MediaType.APPLICATION_JSON).content(INVALID))
                .andExpect(status().isCreated()).andReturn());
    }
}
