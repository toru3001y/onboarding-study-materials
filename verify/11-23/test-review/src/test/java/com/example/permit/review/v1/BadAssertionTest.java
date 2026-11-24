package com.example.permit.review.v1;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.review.support.Dates;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewScheduleException;
import com.example.permit.schedule.ReviewScheduleRepository;
import com.example.permit.schedule.ReviewStatus;
import com.example.permit.schedule.ReviewerCalendarGateway;

/** 観点1のダメな例：assert が仕様を確かめていない。 */
@ExtendWith(MockitoExtension.class)
class BadAssertionTest {

    @Mock
    ReviewerCalendarGateway gateway;
    @Mock
    ReviewScheduleRepository repository;

    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        planner = new ReviewSchedulePlanner(gateway, repository, Dates.CLOCK);
    }

    /** ダメな点：確かめている CANCELLED は、save のモックに返させた値そのもの。 */
    @Test
    void 取消すると取消済みになる() {
        ReviewSchedule confirmed = new ReviewSchedule(1L, "r1", day(10), ReviewKind.DOCUMENT, ReviewStatus.CONFIRMED);
        ReviewSchedule cancelled = confirmed.withStatus(ReviewStatus.CANCELLED);
        when(repository.findById(1L)).thenReturn(Optional.of(confirmed));
        when(repository.save(any())).thenReturn(cancelled);

        ReviewSchedule result = planner.cancel(1L);

        assertEquals(ReviewStatus.CANCELLED, result.getStatus());
        verify(repository).save(any());
    }

    /**
     * ダメな点：親クラスの例外で受けている。gateway のモックは既定で空のリストを返すので、
     * 期間のチェックを通り抜けても「担当できる人がいない」の例外（これも ReviewScheduleException）で通ってしまう。
     */
    @Test
    void 六十一日後は予約できない() {
        assertThrows(ReviewScheduleException.class, () -> planner.plan(day(61), ReviewKind.DOCUMENT));
    }
}
