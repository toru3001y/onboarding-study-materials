package com.example.permit.schedule.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleForm;

/** 実測用：メモリに保持するだけ。 */
@Service
public class ReviewScheduleService {

    private final Map<Long, ReviewSchedule> store = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public ReviewSchedule register(ReviewScheduleForm form) {
        long id = ids.incrementAndGet();
        ReviewSchedule schedule = new ReviewSchedule(id, form.getReceiptNo(), form.getReviewDate(), form.getReviewer());
        store.put(id, schedule);
        return schedule;
    }

    public Optional<ReviewSchedule> find(long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<ReviewSchedule> search(LocalDate date, String reviewer, int limit) {
        return store.values().stream()
                .filter(s -> date.equals(s.reviewDate()))
                .filter(s -> reviewer == null || reviewer.equals(s.reviewer()))
                .sorted((a, b) -> Long.compare(a.id(), b.id()))
                .limit(limit)
                .collect(Collectors.toList());
    }
}
