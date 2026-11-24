package com.example.permit.review.v2;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.InvalidStatusTransitionException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewStatus;

/**
 * 観点2の直し方：差し替えるのは外側（予定表・保存先）だけにして、テスト対象と、その中で使う
 * ドメインのクラス（ReviewSchedule・ReviewStatus）は本物を使う。
 */
class GoodRealLogicTest {

    InMemoryReviewScheduleRepository repository = new InMemoryReviewScheduleRepository();
    ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);

    @Test
    void 六十日後は予約できる() {
        ReviewSchedule saved = planner.plan(day(60), ReviewKind.DOCUMENT);
        assertEquals(ReviewStatus.RESERVED, saved.getStatus());
    }

    @Test
    void 六十一日後は先すぎる() {
        InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                () -> planner.plan(day(61), ReviewKind.DOCUMENT));
        assertEquals(InvalidReviewDateException.Reason.TOO_LATE, e.getReason());
    }

    @Test
    void 完了した予定は取消せない() {
        ReviewSchedule done = repository
                .save(new ReviewSchedule(null, "r1", day(10), ReviewKind.DOCUMENT, ReviewStatus.DONE));

        assertThrows(InvalidStatusTransitionException.class, () -> planner.cancel(done.getId()));
        assertEquals(ReviewStatus.DONE, repository.findById(done.getId()).orElseThrow().getStatus());
    }
}
