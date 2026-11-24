package com.example.permit.schedule;

import java.time.LocalDate;

/** 予定表を照会できなかった（タイムアウトなど）。原因の例外を cause に持つ。 */
public class ScheduleLookupFailedException extends ReviewScheduleException {

    private final LocalDate reviewDate;

    public ScheduleLookupFailedException(LocalDate reviewDate, Throwable cause) {
        super("担当者の予定を照会できませんでした: " + reviewDate, cause);
        this.reviewDate = reviewDate;
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }
}
