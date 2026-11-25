package com.example.permit.schedule;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** テスト用のフェイク。ReviewScheduleRepository を実装しているので、インターフェースを変えるとここも変わる。 */
public class InMemoryReviewScheduleRepository implements ReviewScheduleRepository {

    private final Map<Integer, ReviewSchedule> rows = new TreeMap<>();

    public InMemoryReviewScheduleRepository add(ReviewSchedule schedule) {
        rows.put(schedule.id(), schedule);
        return this;
    }

    @Override
    public Optional<ReviewSchedule> findById(int id) {
        return Optional.ofNullable(rows.get(id));
    }

    @Override
    public List<ReviewSchedule> findActive() {
        return rows.values().stream()
                .filter(s -> s.status() == ScheduleStatus.PLANNED || s.status() == ScheduleStatus.CONFIRMED)
                .sorted(Comparator.comparing(ReviewSchedule::reviewDate).thenComparing(ReviewSchedule::id))
                .collect(Collectors.toList());
    }

    @Override
    public int updateStatus(int id, ScheduleStatus from, ScheduleStatus to) {
        ReviewSchedule current = rows.get(id);
        if (current == null || current.status() != from) {
            return 0;
        }
        rows.put(id, current.withStatus(to));
        return 1;
    }
}
