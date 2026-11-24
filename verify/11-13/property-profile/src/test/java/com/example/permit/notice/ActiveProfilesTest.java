package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/** テストでは @ActiveProfiles で指定する。 */
@SpringJUnitConfig({ SenderProfileConfig.class, NoticeService.class })
@ActiveProfiles("postal")
class ActiveProfilesTest {

    @Autowired
    NoticeService noticeService;

    @Test
    void ActiveProfilesで指定したプロファイルのBeanが注入される() {
        assertEquals("postal", noticeService.channel());
    }
}
