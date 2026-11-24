package com.example.permit.schedule;

import java.time.LocalDate;
import java.util.Objects;

/**
 * 審査予定。状態を変えるときは withStatus で新しいインスタンスを作る（このインスタンスは変わらない）。
 * 観点2でモックにして見せるため、final にしていない。
 */
public class ReviewSchedule {

    private final Long id;
    private final String reviewerId;
    private final LocalDate reviewDate;
    private final ReviewKind kind;
    private final ReviewStatus status;

    public ReviewSchedule(Long id, String reviewerId, LocalDate reviewDate, ReviewKind kind, ReviewStatus status) {
        this.id = id;
        this.reviewerId = reviewerId;
        this.reviewDate = reviewDate;
        this.kind = kind;
        this.status = Objects.requireNonNull(status, "status");
    }

    /** 予定表に予約を入れたあとの、まだ保存していない審査予定（id なし、予約済み）。 */
    public static ReviewSchedule reserved(Reservation reservation) {
        return new ReviewSchedule(null, reservation.reviewerId(), reservation.date(), reservation.kind(),
                ReviewStatus.RESERVED);
    }

    public ReviewSchedule withId(long newId) {
        return new ReviewSchedule(newId, reviewerId, reviewDate, kind, status);
    }

    public ReviewSchedule withStatus(ReviewStatus newStatus) {
        return new ReviewSchedule(id, reviewerId, reviewDate, kind, newStatus);
    }

    /** 今の状態から next に変えてよいか。規則は ReviewStatus#canChangeTo にある。 */
    public boolean canChangeTo(ReviewStatus next) {
        return status.canChangeTo(next);
    }

    public Long getId() {
        return id;
    }

    public String getReviewerId() {
        return reviewerId;
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public ReviewKind getKind() {
        return kind;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "ReviewSchedule[id=" + id + ", reviewer=" + reviewerId + ", date=" + reviewDate + ", kind=" + kind
                + ", status=" + status + "]";
    }
}
