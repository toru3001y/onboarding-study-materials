package com.example.permit.review.v4;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.CalendarTimeoutException;
import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.ReservationFailedException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewStatus;

/** 観点4のダメな例：代表値だけを確かめ、異常系は「例外が出なかったとき」を確かめていない。 */
class BadCoverageTest {

    InMemoryReviewScheduleRepository repository = new InMemoryReviewScheduleRepository();

    /** ダメな点：範囲の真ん中あたりの値だけ。 */
    @ParameterizedTest(name = "{0} 日後は予約できる")
    @ValueSource(ints = { 15 })
    void 範囲内なら予約できる(int daysAfter) {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);
        assertEquals(ReviewStatus.RESERVED, planner.plan(day(daysAfter), ReviewKind.DOCUMENT).getStatus());
    }

    /** ダメな点：範囲から大きく外れた値だけ。 */
    @ParameterizedTest(name = "{0} 日後は TOO_LATE")
    @ValueSource(ints = { 90 })
    void 先すぎる日は予約できない(int daysAfter) {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);
        InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                () -> planner.plan(day(daysAfter), ReviewKind.DOCUMENT));
        assertEquals(InvalidReviewDateException.Reason.TOO_LATE, e.getReason());
    }

    /** ダメな点：try/catch の中でだけ確かめていて、例外が出なかったときに fail() しない。 */
    @Test
    void 予約に失敗したら例外() {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1").failReserve(),
                repository, Dates.CLOCK);
        try {
            planner.plan(day(15), ReviewKind.DOCUMENT);
        } catch (ReservationFailedException e) {
            assertEquals(CalendarTimeoutException.class, e.getCause().getClass());
        }
    }
}
