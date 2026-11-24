package com.example.permit.verify.mock;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.WebConfig;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.service.ReviewScheduleService;
import com.example.permit.verify.MockServiceConfig;
import com.example.permit.verify.Show;

/** モックの Bean にスタブを書き、reset しないで終わる。 */
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class M01StubTest {

    /** M02 が「M01 の後に動いたか」を知るための印。 */
    static volatile boolean ran;

    @Autowired
    ReviewScheduleService service;

    @Test
    void スタブを書いて呼ぶ(WebApplicationContext wac) throws Exception {
        when(service.find(1L)).thenReturn(Optional.of(new ReviewSchedule(1L, "R-0001", LocalDate.of(2026, 11, 20), "sato")));
        var r = MockMvcBuilders.webAppContextSetup(wac).build()
                .perform(get("/review-schedules/1")).andExpect(status().isOk()).andReturn();
        Show.print("M01 GET", r);
        System.out.println("[mock] M01 のモック=" + System.identityHashCode(service));
        ran = true;
    }
}
