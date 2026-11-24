package com.example.permit.review.v5;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import com.example.permit.schedule.ReviewerCalendarGateway;

/** 観点5のダメな例（-Pversion-mix で動かす）：Boot のアノテーション。現場の構成（Boot なし）ではコンパイルできない。 */
@SpringBootTest
class BootAnnotationTest {

    @MockBean
    ReviewerCalendarGateway gateway;

    @Test
    void contextLoads() {
    }
}
