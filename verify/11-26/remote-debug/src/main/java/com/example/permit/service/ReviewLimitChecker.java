package com.example.permit.service;

/** 予約できる日数の上限を確かめる。ctor-throws のプロファイルで、設定値なしで作られて例外を投げる。 */
public class ReviewLimitChecker {

    private final int maxDays;

    public ReviewLimitChecker(String maxDaysSetting) {
        if (maxDaysSetting == null) {
            throw new IllegalStateException("review.max-days is not set");
        }
        this.maxDays = Integer.parseInt(maxDaysSetting);
    }

    public boolean isWithin(int daysAhead) {
        return daysAhead <= maxDays;
    }
}
