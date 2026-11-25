package com.example.permit.schedule.web;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.permit.schedule.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.Messages;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleService;
import com.example.permit.schedule.ScheduleLabels;
import com.example.permit.schedule.ScheduleStatus;
import com.example.permit.schedule.ScheduleStatusRule;

class ReviewScheduleControllerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        InMemoryReviewScheduleRepository schedules = new InMemoryReviewScheduleRepository()
                .add(new ReviewSchedule(1, "審査員A", LocalDate.of(2026, 12, 1), ScheduleStatus.CONFIRMED))
                .add(new ReviewSchedule(2, "審査員B", LocalDate.of(2026, 12, 2), ScheduleStatus.PLANNED));
        ResourceBundleMessageSource messages = Messages.create();
        ReviewScheduleController controller = new ReviewScheduleController(
                new ReviewScheduleService(schedules, new ScheduleStatusRule()), schedules, new ScheduleLabels(messages));
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new BusinessExceptionHandler(messages))
                .build();
    }

    @Test
    void 状態はJSONでは定数名の文字列になる() throws Exception {
        MvcResult result = mvc.perform(get("/schedules/1"))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        System.out.println("[json] GET /schedules/1 -> " + body);
        assertTrue(body.contains("\"status\":\"CONFIRMED\""), body);
    }

    @Test
    void 移れない状態は409() throws Exception {
        MvcResult result = mvc.perform(post("/schedules/2/complete"))
                .andExpect(status().isConflict())
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        System.out.println("[json] POST /schedules/2/complete -> " + result.getResponse().getStatus() + " " + body);
        assertTrue(body.contains("\"code\":\"error.schedule.state\""), body);
    }

    @Test
    void ない審査予定は404() throws Exception {
        MvcResult result = mvc.perform(get("/schedules/99"))
                .andExpect(status().isNotFound())
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(body.contains("\"code\":\"error.schedule.notFound\""), body);
    }
}
