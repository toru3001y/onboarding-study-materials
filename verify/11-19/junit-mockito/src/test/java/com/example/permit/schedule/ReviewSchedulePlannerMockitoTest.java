package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 午後（Mockito）の節：予定表をモックに差し替えて、プランナーの分岐を確かめる。
 * 今日は 2026-11-19（木）に固定する。
 */
@ExtendWith(MockitoExtension.class)
class ReviewSchedulePlannerMockitoTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));
    static final LocalDate DATE = LocalDate.of(2026, 11, 20);

    @Mock
    ReviewerCalendarGateway gateway;

    @Captor
    ArgumentCaptor<Reservation> reservationCaptor;

    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        // Clock はモックにしないので、@InjectMocks を使わず自分で組み立てる（InjectMocksTest を参照）
        planner = new ReviewSchedulePlanner(gateway, CLOCK);
    }

    @Test
    void 予定表が返した順で最初の人を予約する() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-02", "R-01"));

        Reservation result = planner.plan(DATE, ReviewKind.DOCUMENT);

        verify(gateway).reserve(reservationCaptor.capture());
        Reservation sent = reservationCaptor.getValue();
        assertEquals(new Reservation("R-02", DATE, ReviewKind.DOCUMENT), sent);
        assertEquals(sent, result);
        System.out.println("[mockito] reserve に渡された引数 -> " + sent);
    }

    @Test
    void 担当できる人がいなければ予約しない() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of());

        ReviewerUnavailableException e = assertThrows(ReviewerUnavailableException.class,
                () -> planner.plan(DATE, ReviewKind.DOCUMENT));

        assertEquals(DATE, e.getReviewDate());
        verify(gateway, never()).reserve(any());
    }

    @Test
    void 照会がタイムアウトしたら原因を持った例外にして予約しない() {
        CalendarTimeoutException timeout = new CalendarTimeoutException("予定表の照会が 3000ms を超えました");
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenThrow(timeout);

        ScheduleLookupFailedException e = assertThrows(ScheduleLookupFailedException.class,
                () -> planner.plan(DATE, ReviewKind.DOCUMENT));

        assertSame(timeout, e.getCause());
        assertEquals("担当者の予定を照会できませんでした: 2026-11-20", e.getMessage());
        verify(gateway, never()).reserve(any());
        System.out.println("[mockito] タイムアウトのスタブ -> " + e + " / cause=" + e.getCause());
    }

    @Test
    void 予約で例外が出たらそのまま伝わる() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));
        // 戻り値が void のメソッドは when(...) に渡せないので doThrow(...).when(mock) の形で書く
        doThrow(new CalendarTimeoutException("予約の登録が 3000ms を超えました")).when(gateway).reserve(any());

        CalendarTimeoutException e = assertThrows(CalendarTimeoutException.class,
                () -> planner.plan(DATE, ReviewKind.DOCUMENT));

        System.out.println("[mockito] reserve のスタブが投げた例外 -> " + e);
    }

    @Test
    void 範囲外の日なら予定表に一度も触らない() {
        assertThrows(InvalidReviewDateException.class, () -> planner.plan(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT));

        verifyNoInteractions(gateway);
    }

    @Test
    void 厳格なスタブでは使われたスタブは検証済みになる() {
        when(gateway.findAvailableReviewers(DATE, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        planner.plan(DATE, ReviewKind.DOCUMENT);

        verify(gateway).reserve(any());
        // findAvailableReviewers を verify していないが、通る（StrictnessTest#寛容なモックでは… と比べる）
        verifyNoMoreInteractions(gateway);
    }
}
