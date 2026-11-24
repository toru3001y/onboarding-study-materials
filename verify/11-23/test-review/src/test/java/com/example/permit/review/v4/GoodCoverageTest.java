package com.example.permit.review.v4;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.CalendarTimeoutException;
import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.ReservationFailedException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewStatus;

/**
 * 観点4の直し方：仕様の境界（種類ごとの準備日数、60日）の内側と外側を両方確かめる。
 * 異常系は assertThrows で、例外が出なければ失敗するように書き、保存されていないことも確かめる。
 */
class GoodCoverageTest {

    InMemoryReviewScheduleRepository repository = new InMemoryReviewScheduleRepository();

    @ParameterizedTest(name = "{0} の {1} 日後は予約できる")
    @CsvSource({ "DOCUMENT, 1", "DOCUMENT, 60", "INTERVIEW, 5", "INTERVIEW, 60", "ONSITE, 7", "ONSITE, 60" })
    void 境界の内側は予約できる(ReviewKind kind, int daysAfter) {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);
        assertEquals(ReviewStatus.RESERVED, planner.plan(day(daysAfter), kind).getStatus());
    }

    @ParameterizedTest(name = "{0} の {1} 日後は {2}")
    @CsvSource({ "DOCUMENT, 0, TOO_EARLY", "DOCUMENT, 61, TOO_LATE", "INTERVIEW, 4, TOO_EARLY",
            "INTERVIEW, 61, TOO_LATE", "ONSITE, 6, TOO_EARLY", "ONSITE, 61, TOO_LATE" })
    void 境界の外側は断られる(ReviewKind kind, int daysAfter, InvalidReviewDateException.Reason reason) {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);
        InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                () -> planner.plan(day(daysAfter), kind));
        assertEquals(reason, e.getReason());
    }

    @Test
    void 予約に失敗したら例外で保存もしない() {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1").failReserve(),
                repository, Dates.CLOCK);

        ReservationFailedException e = assertThrows(ReservationFailedException.class,
                () -> planner.plan(day(15), ReviewKind.DOCUMENT));

        assertAll(
                () -> assertInstanceOf(CalendarTimeoutException.class, e.getCause()),
                () -> assertEquals(0, repository.count()));
    }
}
