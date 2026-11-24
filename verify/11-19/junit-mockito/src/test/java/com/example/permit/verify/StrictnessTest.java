package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.exceptions.verification.NoInteractionsWanted;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewerCalendarGateway;
import com.example.permit.schedule.ReviewerUnavailableException;

/**
 * 厳格なスタブ（MockitoExtension の既定）のうち、テストが成功するもの。
 * 失敗するもの（不要なスタブ、引数の違うスタブ）は StrictStubsFailureDemoTest（-P failure-demo）で動かす。
 */
@ExtendWith(MockitoExtension.class)
class StrictnessTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));
    static final LocalDate STUBBED = LocalDate.of(2026, 11, 20);
    static final LocalDate OTHER = LocalDate.of(2026, 11, 24);

    @Mock
    ReviewerCalendarGateway gateway;

    @Mock(lenient = true)
    ReviewerCalendarGateway lenientGateway;

    @Test
    void テストのファイルから違う引数で呼んでもPotentialStubbingProblemにならない() {
        when(gateway.findAvailableReviewers(STUBBED, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        // スタブと呼び出しが同じソースファイルにあると、引数の違いは問題として扱われない
        List<String> other = gateway.findAvailableReviewers(OTHER, ReviewKind.DOCUMENT);
        List<String> stubbed = gateway.findAvailableReviewers(STUBBED, ReviewKind.DOCUMENT);
        System.out.println("[strict] テストから違う日で呼んだ戻り値 -> " + other + "、スタブした日 -> " + stubbed);
    }

    @Test
    void lenientを付けると引数が違っても例外にならず既定値が返る() {
        lenient().when(gateway.findAvailableReviewers(STUBBED, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(gateway, CLOCK);

        // スタブは 11/20、プランナーは 11/24 で照会する → スタブに当たらず空のリスト → 担当者なし
        ReviewerUnavailableException e = assertThrows(ReviewerUnavailableException.class,
                () -> planner.plan(OTHER, ReviewKind.DOCUMENT));
        System.out.println("[strict] lenient で引数違い -> " + e.getMessage());
    }

    @Test
    void 寛容なモックでは使われたスタブも検証済みにならない() {
        when(lenientGateway.findAvailableReviewers(STUBBED, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(lenientGateway, CLOCK);

        planner.plan(STUBBED, ReviewKind.DOCUMENT);

        verify(lenientGateway).reserve(any());
        NoInteractionsWanted e = assertThrows(NoInteractionsWanted.class, () -> verifyNoMoreInteractions(lenientGateway));
        System.out.println("[strict] 寛容なモックでの verifyNoMoreInteractions -> " + e.getClass().getName() + e.getMessage());
    }
}
