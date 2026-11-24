package com.example.permit.schedule;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 審査日を決めて、担当者の予定表に予約を入れる。
 *
 * <ul>
 * <li>予約できるのは「今日 + 種類ごとの準備日数」から「今日 + 60日」まで（両端を含む）</li>
 * <li>土日は予約できない</li>
 * <li>担当できる人が複数いれば、予定表が返した順で最初の人にする</li>
 * </ul>
 */
public class ReviewSchedulePlanner {

    static final int MAX_DAYS_AHEAD = 60;

    private final ReviewerCalendarGateway gateway;
    private final Clock clock;

    public ReviewSchedulePlanner(ReviewerCalendarGateway gateway, Clock clock) {
        this.gateway = gateway;
        this.clock = clock;
    }

    public Reservation plan(LocalDate reviewDate, ReviewKind kind) {
        Objects.requireNonNull(reviewDate, "reviewDate");
        Objects.requireNonNull(kind, "kind");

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
        gateway.reserve(reservation);
        return reservation;
    }
}
