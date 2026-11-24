package com.example.permit.review;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** review_schedule_event（審査予定の状態の履歴）に1行足す。 */
@Repository
public class ReviewScheduleEventRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ReviewScheduleEventRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int insert(int scheduleId, String status, String note) {
        return jdbc.update(
                "INSERT INTO review_schedule_event (schedule_id, status, note) VALUES (:scheduleId, :status, :note)",
                new MapSqlParameterSource()
                        .addValue("scheduleId", scheduleId)
                        .addValue("status", status)
                        .addValue("note", note));
    }
}
