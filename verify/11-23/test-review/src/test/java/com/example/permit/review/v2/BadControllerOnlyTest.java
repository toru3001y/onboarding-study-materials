package com.example.permit.review.v2;

import static com.example.permit.review.support.Dates.day;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.permit.schedule.CalendarTimeoutException;
import com.example.permit.schedule.Reservation;
import com.example.permit.schedule.ReservationFailedException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.web.ReviewScheduleController;
import com.example.permit.schedule.web.ScheduleAdvice;

/**
 * 観点2のダメな例：予約に失敗したときの扱いを、Service（Planner）をモックにした Controller のテストだけで済ませている。
 * Controller のテストで Service をモックにすること自体は普通のやり方。問題は、Service の中の例外の扱いを
 * どこでも本物で確かめていないこと。
 */
@ExtendWith(MockitoExtension.class)
class BadControllerOnlyTest {

    @Mock
    ReviewSchedulePlanner planner;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ReviewScheduleController(planner))
                .setControllerAdvice(new ScheduleAdvice()).build();
    }

    @Test
    void 予約に失敗したら503() throws Exception {
        Reservation reservation = new Reservation("r1", day(15), ReviewKind.DOCUMENT);
        when(planner.plan(any(), any()))
                .thenThrow(new ReservationFailedException(reservation, new CalendarTimeoutException("timeout")));

        mockMvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reviewDate\":\"" + day(15) + "\",\"kind\":\"DOCUMENT\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("CALENDAR_FAILED"));
    }
}
