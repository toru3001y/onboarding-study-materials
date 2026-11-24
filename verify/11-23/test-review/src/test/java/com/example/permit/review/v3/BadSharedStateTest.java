package com.example.permit.review.v3;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.example.permit.review.support.Dates;
import com.example.permit.review.support.FakeCalendarGateway;
import com.example.permit.review.support.InMemoryReviewScheduleRepository;
import com.example.permit.schedule.InvalidStatusTransitionException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewStatus;

/**
 * 観点3のダメな例：テスト同士が static の保存先を共有し、実行順に頼っている。
 * さらに assertThrows で囲む範囲が広く、どの呼び出しで例外が出ても通る。
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BadSharedStateTest {

    static InMemoryReviewScheduleRepository repository = new InMemoryReviewScheduleRepository();
    static ReviewSchedulePlanner planner = new ReviewSchedulePlanner(new FakeCalendarGateway("r1"), repository,
            Dates.CLOCK);

    @BeforeAll
    static void 予約済みの予定を1件入れる() {
        repository.save(new ReviewSchedule(null, "r1", day(10), ReviewKind.DOCUMENT, ReviewStatus.RESERVED)); // id=1
    }

    @Test
    @Order(1)
    void 予約済みの予定は取消できる() {
        assertEquals(ReviewStatus.CANCELLED, planner.cancel(1L).getStatus());
    }

    /**
     * ダメな点：1件目のテストで id=1 はもう取消済み。そのため confirm(1) で例外が出て、
     * 確かめたいはずの cancel(1) まで進まない。このテストだけを流すと、cancel(1) まで進む。
     */
    @Test
    @Order(2)
    @Tag("alone")
    void 完了した予定は取消できない() {
        assertThrows(InvalidStatusTransitionException.class, () -> {
            planner.confirm(1L);
            planner.complete(1L);
            planner.cancel(1L);
        });
    }
}
