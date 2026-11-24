package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;
import com.example.permit.schedule.ReviewScheduleForm;
import com.example.permit.schedule.service.ReviewScheduleService;

/** -P no-jsr310 のときだけ動く。 */
@EnabledIf("com.example.permit.verify.Classpath#jacksonWithoutJsr310")
@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class WithoutJsr310Test {

    private static void printChain(String label, Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            String msg = String.valueOf(c.getMessage());
            System.out.println("[" + label + "] " + c.getClass().getName() + ": " + msg.split("\\R")[0]);
        }
    }

    @Test
    void jsr310がないときのLocalDateの入出力(WebApplicationContext wac) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        // 入力側：LocalDate を読めない
        Throwable in = assertThrows(Exception.class, () -> mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).content(JsonTest.VALID)));
        printChain("POST valid (no jsr310)", in);

        // 出力側を見るため、Service に直接1件入れる
        var form = new ReviewScheduleForm();
        form.setReceiptNo("R-0009");
        form.setReviewDate(LocalDate.of(2026, 11, 20));
        form.setReviewer("sato");
        long id = wac.getBean(ReviewScheduleService.class).register(form).id();
        // 出力側：LocalDate を書けない
        Throwable out = assertThrows(Exception.class, () -> mvc.perform(get("/review-schedules/" + id)));
        printChain("GET /review-schedules/" + id + " (no jsr310)", out);
        // どちらも DefaultHandlerExceptionResolver が扱わない HttpMessageConversionException で、DispatcherServlet の外へ出る
        assertEquals(HttpMessageConversionException.class, in.getCause().getClass());
        assertEquals(HttpMessageConversionException.class, out.getCause().getClass());
    }
}
