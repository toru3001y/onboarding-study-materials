package com.example.permit.review.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleRepository;

/** 手書きの代役。Map に入れるだけ。id は 1 から順に振る。 */
public class InMemoryReviewScheduleRepository implements ReviewScheduleRepository {

    private final Map<Long, ReviewSchedule> rows = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Optional<ReviewSchedule> findById(long id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public ReviewSchedule save(ReviewSchedule schedule) {
        ReviewSchedule saved = schedule.getId() == null ? schedule.withId(nextId++) : schedule;
        rows.put(saved.getId(), saved);
        return saved;
    }

    public int count() {
        return rows.size();
    }
}
