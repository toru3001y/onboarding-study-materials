package com.example.permit.verify.mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.WebConfig;
import com.example.permit.schedule.service.ReviewScheduleService;
import com.example.permit.verify.MockServiceConfig;
import com.example.permit.verify.Show;

/** M01 と同じ設定。各テストの前に Mockito.reset で戻す。 */
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class M03ResetTest {

    @Autowired
    ReviewScheduleService service;

    @BeforeEach
    void resetMock() {
        reset(service);
    }

    @Test
    void resetした後はスタブも呼び出しの記録も消える(WebApplicationContext wac) throws Exception {
        assertTrue(mockingDetails(service).getInvocations().isEmpty());
        var r = MockMvcBuilders.webAppContextSetup(wac).build().perform(get("/review-schedules/1")).andReturn();
        Show.print("M03 GET（reset 後）", r);
        assertEquals(404, r.getResponse().getStatus());
    }
}
