package com.example.permit.schedule;

import java.time.LocalDate;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/** 審査予定の登録で受け取る JSON。 */
public class ReviewScheduleForm {

    @NotBlank
    @Pattern(regexp = "R-\\d{4}")
    private String receiptNo;

    @NotNull
    private LocalDate reviewDate;

    @NotBlank
    @Size(max = 20)
    private String reviewer;

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public void setReviewDate(LocalDate reviewDate) {
        this.reviewDate = reviewDate;
    }

    public String getReviewer() {
        return reviewer;
    }

    public void setReviewer(String reviewer) {
        this.reviewer = reviewer;
    }
}
