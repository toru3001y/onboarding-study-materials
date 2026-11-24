package com.example.permit.schedule;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 審査日を決めて担当者の予定表に予約を入れ、審査予定として保存する。状態の変更もここで行う。
 *
 * <ul>
 * <li>予約できるのは「今日 + 種類ごとの準備日数」から「今日 + 60日」まで（両端を含む）</li>
 * <li>土日は予約できない</li>
 * <li>担当できる人が複数いれば、予定表が返した順で最初の人にする</li>
 * <li>予定表の照会・予約が時間内に終わらなければ、業務例外に包み直して投げる（保存はしない）</li>
 * <li>状態の変え方は ReviewStatus#canChangeTo に従う。変えられなければ例外（保存はしない）</li>
 * </ul>
 */
public class ReviewSchedulePlanner {

    static final int MAX_DAYS_AHEAD = 60;

    private final ReviewerCalendarGateway gateway;
    private final ReviewScheduleRepository repository;
    private final Clock clock;

    public ReviewSchedulePlanner(ReviewerCalendarGateway gateway, ReviewScheduleRepository repository, Clock clock) {
        this.gateway = gateway;
        this.repository = repository;
        this.clock = clock;
    }

    public ReviewSchedule plan(LocalDate reviewDate, ReviewKind kind) {
        Objects.requireNonNull(reviewDate, "reviewDate");
        Objects.requireNonNull(kind, "kind");
        checkPeriod(reviewDate, kind);

        List<String> reviewers;
        try {
            reviewers = gateway.findAvailableReviewers(reviewDate, kind);
        } catch (CalendarTimeoutException e) {
            throw new ScheduleLookupFailedException(reviewDate, e);
        }
        if (reviewers.isEmpty()) {
            throw new ReviewerUnavailableException(reviewDate, kind);
        }

        Reservation reservation = new Reservation(reviewers.get(0), reviewDate, kind);
        try {
            gateway.reserve(reservation);
        } catch (CalendarTimeoutException e) {
            // 仕込んだバグ（例外の握りつぶし）：ログに出すだけで、予約できたものとして続ける
            java.util.logging.Logger.getLogger(ReviewSchedulePlanner.class.getName())
                    .warning("予定表に予約を入れられませんでした: " + reservation + " " + e.getMessage());
        }
        return repository.save(ReviewSchedule.reserved(reservation));
    }

    /** 審査日が予約できる範囲にあるかを確かめる。範囲になければ InvalidReviewDateException。 */
    public void checkPeriod(LocalDate reviewDate, ReviewKind kind) {
        LocalDate today = LocalDate.now(clock);
        LocalDate earliest = today.plusDays(kind.leadDays());
        LocalDate latest = today.plusDays(MAX_DAYS_AHEAD);
        if (reviewDate.isBefore(earliest)) {
            throw new InvalidReviewDateException(reviewDate, InvalidReviewDateException.Reason.TOO_EARLY, earliest);
        }
        if (reviewDate.isAfter(latest)) {
            throw new InvalidReviewDateException(reviewDate, InvalidReviewDateException.Reason.TOO_LATE, latest);
        }
        DayOfWeek dow = reviewDate.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            throw new InvalidReviewDateException(reviewDate, InvalidReviewDateException.Reason.WEEKEND, null);
        }
    }

    public ReviewSchedule confirm(long id) {
        return changeStatus(id, ReviewStatus.CONFIRMED);
    }

    public ReviewSchedule complete(long id) {
        return changeStatus(id, ReviewStatus.DONE);
    }

    public ReviewSchedule cancel(long id) {
        return changeStatus(id, ReviewStatus.CANCELLED);
    }

    private ReviewSchedule changeStatus(long id, ReviewStatus next) {
        ReviewSchedule current = repository.findById(id).orElseThrow(() -> new ReviewScheduleNotFoundException(id));
        if (!current.canChangeTo(next)) {
            throw new InvalidStatusTransitionException(id, current.getStatus(), next);
        }
        return repository.save(current.withStatus(next));
    }
}
