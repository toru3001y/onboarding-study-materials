package com.example.permit.review.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * テストで使う「今日」。2026-11-05（木）に固定する。
 * 1日後 11/6（金）、4日後 11/9（月）、5日後 11/10（火）、6日後 11/11（水）、7日後 11/12（木）、
 * 15日後 11/20（金）、60日後 2027-01-04（月）、61日後 2027-01-05（火）、90日後 2027-02-03（水）。どれも平日。
 */
public final class Dates {

    public static final LocalDate TODAY = LocalDate.of(2026, 11, 5);
    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-05T00:00:00Z"), ZoneOffset.UTC);

    private Dates() {
    }

    public static LocalDate day(int daysAfterToday) {
        return TODAY.plusDays(daysAfterToday);
    }
}
