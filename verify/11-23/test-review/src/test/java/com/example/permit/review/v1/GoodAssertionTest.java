package com.example.permit.review.v1;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.review.support.Dates;
import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.InvalidStatusTransitionException;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewScheduleRepository;
import com.example.permit.schedule.ReviewStatus;
import com.example.permit.schedule.ReviewerCalendarGateway;

/** 観点1の直し方：テスト対象が「何をしたか」を、モックの戻り値ではなく引数・例外の中身で確かめる。 */
@ExtendWith(MockitoExtension.class)
class GoodAssertionTest {

    @Mock
    ReviewerCalendarGateway gateway;
    @Mock
    ReviewScheduleRepository repository;
    @Captor
    ArgumentCaptor<ReviewSchedule> saved;

    ReviewSchedulePlanner planner;

    @BeforeEach
    void setUp() {
        planner = new ReviewSchedulePlanner(gateway, repository, Dates.CLOCK);
    }

    @Test
    void 取消すると取消済みとして保存される() {
        ReviewSchedule confirmed = new ReviewSchedule(1L, "r1", day(10), ReviewKind.DOCUMENT, ReviewStatus.CONFIRMED);
        when(repository.findById(1L)).thenReturn(Optional.of(confirmed));

        planner.cancel(1L);

        verify(repository).save(saved.capture());
        assertAll(
                () -> assertEquals(1L, saved.getValue().getId()),
                () -> assertEquals(ReviewStatus.CANCELLED, saved.getValue().getStatus()));
    }

    @Test
    void 完了した予定は取消せず保存もしない() {
        ReviewSchedule done = new ReviewSchedule(1L, "r1", day(10), ReviewKind.DOCUMENT, ReviewStatus.DONE);
        when(repository.findById(1L)).thenReturn(Optional.of(done));

        InvalidStatusTransitionException e = assertThrows(InvalidStatusTransitionException.class,
                () -> planner.cancel(1L));

        assertAll(
                () -> assertEquals(ReviewStatus.DONE, e.getFrom()),
                () -> assertEquals(ReviewStatus.CANCELLED, e.getTo()));
        verify(repository, never()).save(any());
    }

    @Test
    void 六十一日後は先すぎるとして断られ予定表も見ない() {
        InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                () -> planner.plan(day(61), ReviewKind.DOCUMENT));

        assertAll(
                () -> assertEquals(InvalidReviewDateException.Reason.TOO_LATE, e.getReason()),
                () -> assertEquals(day(60), e.getLimit()));
        verifyNoInteractions(gateway, repository);
    }
}
