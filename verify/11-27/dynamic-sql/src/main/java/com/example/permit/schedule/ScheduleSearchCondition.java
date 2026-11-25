package com.example.permit.schedule;

import java.time.LocalDate;

/**
 * 審査予定の検索条件。status・from・to・reviewerKeyword は、null（または空文字）なら条件にしない。
 * page は 1 始まり。
 */
public record ScheduleSearchCondition(String status, LocalDate from, LocalDate to, String reviewerKeyword,
        int page, int size) {

    public ScheduleSearchCondition {
        if (page < 1) {
            throw new IllegalArgumentException("page は 1 以上: " + page);
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size は 1〜100: " + size);
        }
    }

    /** 条件なしの1ページ目。 */
    public static ScheduleSearchCondition all(int page, int size) {
        return new ScheduleSearchCondition(null, null, null, null, page, size);
    }

    public int offset() {
        return (page - 1) * size;
    }
}
