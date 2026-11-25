package com.example.permit.schedule;

import java.util.List;
import java.util.Optional;

/** 審査予定の読み書き。本番は JdbcReviewScheduleRepository、テストは InMemoryReviewScheduleRepository。 */
public interface ReviewScheduleRepository {

    Optional<ReviewSchedule> findById(int id);

    /** 終わっていない審査予定（予定・確定）を、審査日の順に返す。 */
    List<ReviewSchedule> findActive();

    /** 状態が from のときだけ to に変える。変えた行数を返す。 */
    int updateStatus(int id, ScheduleStatus from, ScheduleStatus to);
}
