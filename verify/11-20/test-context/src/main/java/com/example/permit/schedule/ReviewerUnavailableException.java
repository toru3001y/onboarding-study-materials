package com.example.permit.schedule;

/** 業務例外：審査担当者が不在で、審査予定を入れられない。 */
public class ReviewerUnavailableException extends RuntimeException {

    private final String reviewer;

    public ReviewerUnavailableException(String reviewer) {
        super("reviewer is unavailable: " + reviewer);
        this.reviewer = reviewer;
    }

    public String getReviewer() {
        return reviewer;
    }
}
