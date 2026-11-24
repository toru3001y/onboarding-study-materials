package com.example.permit.schedule;

import java.time.Clock;
import java.time.LocalDate;

/**
 * わざと壊したプランナー。範囲・土日の確認をせず、予定表に予約も入れず、担当者も固定の値を返す。
 * 「モックの戻り値を assert しているだけ」のテストが、これでも通ってしまうことを見せるためだけに使う。
 */
class BrokenReviewSchedulePlanner extends ReviewSchedulePlanner {

    BrokenReviewSchedulePlanner(ReviewerCalendarGateway gateway, Clock clock) {
        super(gateway, clock);
    }

    @Override
    public Reservation plan(LocalDate reviewDate, ReviewKind kind) {
        return new Reservation("R-99", reviewDate, kind);
    }
}
