package com.example.permit.schedule.web;

import java.time.LocalDate;

import com.example.permit.schedule.ReviewKind;

/** 登録のリクエスト。{"reviewDate":"2027-01-04","kind":"DOCUMENT"} */
public class ReviewScheduleRequest {

    private LocalDate reviewDate;
    private ReviewKind kind;

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public void setReviewDate(LocalDate reviewDate) {
        this.reviewDate = reviewDate;
    }

    public ReviewKind getKind() {
        return kind;
    }

    public void setKind(ReviewKind kind) {
        this.kind = kind;
    }
}
