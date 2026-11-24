package com.example.permit.review.v2;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.web.ReviewScheduleController;
import com.example.permit.schedule.web.ScheduleAdvice;

/**
 * 観点2の直し方：予約に失敗したときの扱いを、本物の Planner を通して確かめる。
 * 差し替えるのは外側（予定表・保存先）だけ。Service 単体のテストで確かめる形は v4 の GoodCoverageTest。
 */
class GoodControllerTest {

    @Test
    void 予定表の予約に失敗したら503で保存もしない() throws Exception {
        InMemoryReviewScheduleRepository repository = new InMemoryReviewScheduleRepository();
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1").failReserve(),
                repository, Dates.CLOCK);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ReviewScheduleController(planner))
                .setControllerAdvice(new ScheduleAdvice()).build();

        mockMvc.perform(post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reviewDate\":\"" + day(15) + "\",\"kind\":\"DOCUMENT\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("CALENDAR_FAILED"));
        assertEquals(0, repository.count());
    }
}
