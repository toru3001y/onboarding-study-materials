package com.example.permit.schedule;

import java.time.LocalDate;

/** 審査日が、予約できる範囲にない。 */
public class InvalidReviewDateException extends ReviewScheduleException {

    public enum Reason {
        TOO_EARLY, TOO_LATE, WEEKEND
    }

    private final LocalDate reviewDate;
    private final Reason reason;
    private final LocalDate limit;

    public InvalidReviewDateException(LocalDate reviewDate, Reason reason, LocalDate limit) {
        super(message(reviewDate, reason, limit));
        this.reviewDate = reviewDate;
        this.reason = reason;
        this.limit = limit;
    }

    private static String message(LocalDate reviewDate, Reason reason, LocalDate limit) {
        return switch (reason) {
        case TOO_EARLY -> "審査日が早すぎます: " + reviewDate + "（最短 " + limit + "）";
        case TOO_LATE -> "審査日が先すぎます: " + reviewDate + "（最長 " + limit + "）";
        case WEEKEND -> "土日は審査できません: " + reviewDate;
        };
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public Reason getReason() {
        return reason;
    }

    /** TOO_EARLY なら最短の日、TOO_LATE なら最長の日。WEEKEND なら null。 */
    public LocalDate getLimit() {
        return limit;
    }
}
