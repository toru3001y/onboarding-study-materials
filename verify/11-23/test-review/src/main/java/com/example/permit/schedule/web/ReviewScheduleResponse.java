package com.example.permit.schedule.web;

import com.example.permit.schedule.ReviewSchedule;

/** 登録の応答。日付は文字列にして返す（JSON の日付の形式は 11/17・11/20 で扱った）。 */
public class ReviewScheduleResponse {

    private final Long id;
    private final String reviewerId;
    private final String reviewDate;
    private final String status;

    private ReviewScheduleResponse(Long id, String reviewerId, String reviewDate, String status) {
        this.id = id;
        this.reviewerId = reviewerId;
        this.reviewDate = reviewDate;
        this.status = status;
    }

    public static ReviewScheduleResponse of(ReviewSchedule schedule) {
        return new ReviewScheduleResponse(schedule.getId(), schedule.getReviewerId(),
                String.valueOf(schedule.getReviewDate()), schedule.getStatus().name());
    }

    public Long getId() {
        return id;
    }

    public String getReviewerId() {
        return reviewerId;
    }

    public String getReviewDate() {
        return reviewDate;
    }

    public String getStatus() {
        return status;
    }
}
