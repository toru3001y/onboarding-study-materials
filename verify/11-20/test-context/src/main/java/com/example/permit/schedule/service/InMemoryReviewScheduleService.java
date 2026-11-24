package com.example.permit.schedule.service;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleForm;
import com.example.permit.schedule.ReviewerUnavailableException;

/** 実測用：メモリに保持するだけ。"tanaka" は不在として扱う。 */
@Service
public class InMemoryReviewScheduleService implements ReviewScheduleService {

    private static final Set<String> UNAVAILABLE = Set.of("tanaka");

    private final Map<Long, ReviewSchedule> store = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public InMemoryReviewScheduleService() {
        // コンテキストが作られた回数を、ログで数えられるようにする
        System.out.println("[bean] InMemoryReviewScheduleService を生成 " + System.identityHashCode(this));
    }

    @Override
    public ReviewSchedule register(ReviewScheduleForm form) {
        if (UNAVAILABLE.contains(form.getReviewer())) {
            throw new ReviewerUnavailableException(form.getReviewer());
        }
        long id = ids.incrementAndGet();
        ReviewSchedule schedule = new ReviewSchedule(id, form.getReceiptNo(), form.getReviewDate(), form.getReviewer());
        store.put(id, schedule);
        return schedule;
    }

    @Override
    public Optional<ReviewSchedule> find(long id) {
        return Optional.ofNullable(store.get(id));
    }
}
