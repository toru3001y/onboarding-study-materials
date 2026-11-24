package com.example.permit.review.v3;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.InvalidStatusTransitionException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewStatus;

/**
 * 観点3の直し方：準備はテストごとに作り直し（static にしない）、前提の状態はそのテストの中で作る。
 * assertThrows で囲むのは、確かめたい1つの呼び出しだけにする。
 */
class GoodIsolatedTest {

    InMemoryReviewScheduleRepository repository;
    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        repository = new InMemoryReviewScheduleRepository();
        planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository, Dates.CLOCK);
    }

    @Test
    void 予約済みの予定は取消できる() {
        long id = repository.save(schedule(ReviewStatus.RESERVED)).getId();
        assertEquals(ReviewStatus.CANCELLED, planner.cancel(id).getStatus());
    }

    @Test
    void 完了した予定は取消できない() {
        long id = repository.save(schedule(ReviewStatus.RESERVED)).getId();
        planner.confirm(id);
        planner.complete(id);

        InvalidStatusTransitionException e = assertThrows(InvalidStatusTransitionException.class,
                () -> planner.cancel(id));
        assertEquals(ReviewStatus.DONE, e.getFrom());
    }

    private static ReviewSchedule schedule(ReviewStatus status) {
        return new ReviewSchedule(null, "r1", day(10), ReviewKind.DOCUMENT, status);
    }
}
