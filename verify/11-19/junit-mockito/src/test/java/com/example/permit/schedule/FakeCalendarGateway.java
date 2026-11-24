package com.example.permit.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 午前（JUnit 5）の節で使う、手書きの代役。Mockito を使わずに外部呼び出しを差し替える。 */
class FakeCalendarGateway implements ReviewerCalendarGateway {

    private List<String> reviewers = List.of();
    private boolean timeout;

    int lookupCount;
    final List<Reservation> reservations = new ArrayList<>();

    void available(String... reviewerIds) {
        this.reviewers = List.of(reviewerIds);
    }

    void timeout() {
        this.timeout = true;
    }

    @Override
    public List<String> findAvailableReviewers(LocalDate date, ReviewKind kind) {
        lookupCount++;
        if (timeout) {
            throw new CalendarTimeoutException("予定表の照会が 3000ms を超えました");
        }
        return reviewers;
    }

    @Override
    public void reserve(Reservation reservation) {
        reservations.add(reservation);
    }
}
