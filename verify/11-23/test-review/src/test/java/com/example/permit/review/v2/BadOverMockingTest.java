package com.example.permit.review.v2;

import static com.example.permit.review.support.Dates.day;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

/** 観点2のダメな例：テスト対象の処理（期間のチェック、状態の規則）まで差し替えている。 */
@ExtendWith(MockitoExtension.class)
class BadOverMockingTest {

    @Mock
    ReviewerCalendarGateway gateway;
    @Mock
    ReviewScheduleRepository repository;

    /** ダメな点：確かめたい期間のチェックを spy で「61日後なら例外」と決めてしまっている。 */
    @Test
    void 六十一日後は先すぎる_spyで期間チェックを差し替え() {
        ReviewSchedulePlanner planner = spy(new ReviewSchedulePlanner(gateway, repository, Dates.CLOCK));
        doThrow(new InvalidReviewDateException(day(61), InvalidReviewDateException.Reason.TOO_LATE, day(60)))
                .when(planner).checkPeriod(day(61), ReviewKind.DOCUMENT);

        assertThrows(InvalidReviewDateException.class, () -> planner.plan(day(61), ReviewKind.DOCUMENT));
    }

    /** ダメな点：状態の規則（canChangeTo）を持つ ReviewSchedule をモックにして、答えを決めてしまっている。 */
    @Test
    void 完了した予定は取消せない_審査予定をモックにする() {
        ReviewSchedulePlanner planner = new ReviewSchedulePlanner(gateway, repository, Dates.CLOCK);
        ReviewSchedule done = mock(ReviewSchedule.class);
        when(done.canChangeTo(ReviewStatus.CANCELLED)).thenReturn(false);
        when(repository.findById(1L)).thenReturn(Optional.of(done));

        assertThrows(InvalidStatusTransitionException.class, () -> planner.cancel(1L));
    }
}
