package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.example.permit.schedule.InvalidReviewDateException.Reason;

/**
 * 午前（JUnit 5）の節：状態ごとに @Nested でまとめ、境界値を @ParameterizedTest で並べ、
 * 例外は assertThrows で中身まで確かめる。外部呼び出しは手書きの代役（FakeCalendarGateway）に差し替える。
 * 今日は 2026-11-19（木）に固定する。
 */
class ReviewSchedulePlannerTest {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));

    FakeCalendarGateway gateway;
    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        gateway = new FakeCalendarGateway();
        planner = new ReviewSchedulePlanner(gateway, CLOCK);
    }

    @Nested
    class 審査日が予約できる範囲にあるとき {

        @Nested
        class 担当できる人がいれば {

            @BeforeEach
            void 二人空いている() {
                gateway.available("R-02", "R-01");
            }

            @ParameterizedTest(name = "{0} は {1}（最短の日）に予約できる")
            @CsvSource({
                    "DOCUMENT,  2026-11-20",
                    "INTERVIEW, 2026-11-24",
                    "ONSITE,    2026-11-26"
            })
            void 最短の日に予約できる(ReviewKind kind, LocalDate date) {
                Reservation r = planner.plan(date, kind);

                assertEquals(new Reservation("R-02", date, kind), r);
                assertEquals(1, gateway.reservations.size());
                assertEquals(r, gateway.reservations.get(0));
            }

            @Test
            void 最長の日に予約できる() {
                LocalDate latest = LocalDate.of(2027, 1, 18); // 今日 + 60日（月）

                Reservation r = planner.plan(latest, ReviewKind.DOCUMENT);

                assertEquals(latest, r.date());
            }
        }

        @Nested
        class 担当できる人がいなければ {

            @Test
            void ReviewerUnavailableExceptionになり予約しない() {
                LocalDate date = LocalDate.of(2026, 11, 20);

                ReviewerUnavailableException e = assertThrows(ReviewerUnavailableException.class,
                        () -> planner.plan(date, ReviewKind.DOCUMENT));

                assertAll(
                        () -> assertEquals(date, e.getReviewDate()),
                        () -> assertEquals(ReviewKind.DOCUMENT, e.getKind()),
                        () -> assertTrue(gateway.reservations.isEmpty()));
            }
        }

        @Nested
        class 予定表の照会がタイムアウトしたら {

            @BeforeEach
            void タイムアウトさせる() {
                gateway.timeout();
            }

            @Test
            void 原因を持ったScheduleLookupFailedExceptionになり予約しない() {
                LocalDate date = LocalDate.of(2026, 11, 20);

                ScheduleLookupFailedException e = assertThrows(ScheduleLookupFailedException.class,
                        () -> planner.plan(date, ReviewKind.DOCUMENT));

                assertAll(
                        () -> assertEquals(date, e.getReviewDate()),
                        () -> assertInstanceOf(CalendarTimeoutException.class, e.getCause()),
                        () -> assertTrue(gateway.reservations.isEmpty()));
            }
        }
    }

    @Nested
    class 審査日が予約できる範囲にないとき {

        @ParameterizedTest(name = "{0} の {1} は早すぎる（最短は {2}）")
        @CsvSource({
                "DOCUMENT,  2026-11-19, 2026-11-20",
                "INTERVIEW, 2026-11-23, 2026-11-24",
                "ONSITE,    2026-11-25, 2026-11-26"
        })
        void 最短の前日はTOO_EARLY(ReviewKind kind, LocalDate date, LocalDate earliest) {
            InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class, () -> planner.plan(date, kind));

            assertAll(
                    () -> assertEquals(Reason.TOO_EARLY, e.getReason()),
                    () -> assertEquals(earliest, e.getLimit()),
                    () -> assertEquals(0, gateway.lookupCount, "予定表を照会しない"));
        }

        @Test
        void 最長の翌日はTOO_LATE() {
            InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                    () -> planner.plan(LocalDate.of(2027, 1, 19), ReviewKind.DOCUMENT));

            assertAll(
                    () -> assertEquals(Reason.TOO_LATE, e.getReason()),
                    () -> assertEquals(LocalDate.of(2027, 1, 18), e.getLimit()),
                    () -> assertEquals(0, gateway.lookupCount));
        }

        @ParameterizedTest
        @EnumSource(value = DayOfWeek.class, names = { "SATURDAY", "SUNDAY" })
        void 土日はWEEKEND(DayOfWeek dow) {
            LocalDate date = LocalDate.of(2026, 11, 30).with(TemporalAdjusters.next(dow));

            InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                    () -> planner.plan(date, ReviewKind.DOCUMENT));

            assertAll(
                    () -> assertEquals(Reason.WEEKEND, e.getReason()),
                    () -> assertNull(e.getLimit()),
                    () -> assertEquals(0, gateway.lookupCount));
        }
    }

    @Test
    void 審査日がnullならNullPointerException() {
        NullPointerException e = assertThrows(NullPointerException.class, () -> planner.plan(null, ReviewKind.DOCUMENT));
        assertEquals("reviewDate", e.getMessage());
    }
}
