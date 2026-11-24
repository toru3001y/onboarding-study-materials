package com.example.permit.review.support;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.example.permit.schedule.CalendarTimeoutException;
import com.example.permit.schedule.Reservation;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewerCalendarGateway;

/** 手書きの代役。担当できる人はいつも reviewers。failReserve() を呼ぶと、予約でタイムアウトする。 */
public class FakeCalendarGateway implements ReviewerCalendarGateway {

    private final List<String> reviewers;
    private final List<Reservation> reserved = new ArrayList<>();
    private boolean failReserve;

    public FakeCalendarGateway(String... reviewers) {
        this.reviewers = List.of(reviewers);
    }

    public FakeCalendarGateway failReserve() {
        this.failReserve = true;
        return this;
    }

    @Override
    public List<String> findAvailableReviewers(LocalDate date, ReviewKind kind) {
        return reviewers;
    }

    @Override
    public void reserve(Reservation reservation) {
        if (failReserve) {
            throw new CalendarTimeoutException("予定表の予約がタイムアウトしました");
        }
        reserved.add(reservation);
    }

    public List<Reservation> reserved() {
        return reserved;
    }
}
