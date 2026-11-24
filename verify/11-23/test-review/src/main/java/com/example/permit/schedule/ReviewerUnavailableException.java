package com.example.permit.schedule;

import java.time.LocalDate;

/** その日に担当できる人がいない。 */
public class ReviewerUnavailableException extends ReviewScheduleException {

    private final LocalDate reviewDate;
    private final ReviewKind kind;

    public ReviewerUnavailableException(LocalDate reviewDate, ReviewKind kind) {
        super("担当できる人がいません: " + reviewDate + " " + kind);
        this.reviewDate = reviewDate;
        this.kind = kind;
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public ReviewKind getKind() {
        return kind;
    }
}
