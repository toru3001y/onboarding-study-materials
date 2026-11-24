package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewerCalendarGateway;

/**
 * 厳格なスタブで失敗するテスト。既定の mvn test では動かない。
 * mvn -B test -P failure-demo で動かし、出力を log/mvn-test-failure-demo.log に残した。
 */
@Tag("failure-demo")
@ExtendWith(MockitoExtension.class)
class StrictStubsFailureDemoTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));

    @Mock
    ReviewerCalendarGateway gateway;

    @Test
    void 不要なスタブ() {
        // 「とりあえず全部のテストに書いておく」スタブ。範囲外の日なので、プランナーは照会しない
        when(gateway.findAvailableReviewers(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(gateway, CLOCK);

        assertThrows(InvalidReviewDateException.class, () -> planner.plan(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT));
        // テスト本体はここまで成功する。失敗は、テストの後に MockitoExtension が報告する
    }

    @Test
    void 引数の違うスタブ() {
        // テストでは 11/20 をスタブしたが、プランナーは 11/24 で照会する
        when(gateway.findAvailableReviewers(LocalDate.of(2026, 11, 20), ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(gateway, CLOCK);

        planner.plan(LocalDate.of(2026, 11, 24), ReviewKind.DOCUMENT);
    }

    @Test
    void ほかの理由で失敗したときは不要なスタブを報告しない() {
        when(gateway.findAvailableReviewers(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        assertEquals("期待", "実際", "わざと失敗させる");
    }
}
