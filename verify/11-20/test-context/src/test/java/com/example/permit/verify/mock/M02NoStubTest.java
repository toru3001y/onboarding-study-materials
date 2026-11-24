package com.example.permit.verify.mock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mockingDetails;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.WebConfig;
import com.example.permit.schedule.service.ReviewScheduleService;
import com.example.permit.verify.MockServiceConfig;
import com.example.permit.verify.Show;

/**
 * M01 と同じ設定。スタブを書かずに GET する。
 * 実測のため、わざと M01 の後に動くことに頼っている（M01 が先に動いていなければ、このテストは飛ばす）。
 */
@SpringJUnitWebConfig({ MockServiceConfig.class, WebConfig.class })
class M02NoStubTest {

    @Autowired
    ReviewScheduleService service;

    @Test
    void スタブを書いていないのに200が返る(WebApplicationContext wac) throws Exception {
        assumeTrue(M01StubTest.ran, "M01StubTest が先に動いたときだけ意味がある");
        System.out.println("[mock] M02 のモック=" + System.identityHashCode(service)
                + "、M02 が何もしないうちに記録されている呼び出し=" + mockingDetails(service).getInvocations());
        var r = MockMvcBuilders.webAppContextSetup(wac).build().perform(get("/review-schedules/1")).andReturn();
        Show.print("M02 GET（スタブなし）", r);
        assertEquals(200, r.getResponse().getStatus());
    }
}
