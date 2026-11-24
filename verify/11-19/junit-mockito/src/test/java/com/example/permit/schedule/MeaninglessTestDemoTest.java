package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * わざと壊したプランナー（BrokenReviewSchedulePlanner）に対して、2種類のテストを動かす。
 * 既定の mvn test では動かない。mvn -B test -P failure-demo で動かし、出力を log/mvn-test-failure-demo.log に残した。
 */
@Tag("failure-demo")
@ExtendWith(MockitoExtension.class)
class MeaninglessTestDemoTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));
    static final LocalDate DATE = LocalDate.of(2026, 11, 20);

    @Mock
    ReviewerCalendarGateway gateway;

    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        planner = new BrokenReviewSchedulePlanner(gateway, CLOCK);
    }

    @Test
    void モックの戻り値をassertしているだけのテスト() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        planner.plan(DATE, ReviewKind.DOCUMENT);
        List<String> reviewers = gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT);

        // 確かめているのは「スタブに書いた値がスタブから返ること」だけ。プランナーの中身は何も確かめていない
        assertEquals(List.of("R-01"), reviewers);
    }

    @Test
    void プランナーの結果と外部への呼び出しを確かめるテスト() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        Reservation result = planner.plan(DATE, ReviewKind.DOCUMENT);

        assertEquals(new Reservation("R-01", DATE, ReviewKind.DOCUMENT), result);
        verify(gateway).reserve(result);
    }
}
