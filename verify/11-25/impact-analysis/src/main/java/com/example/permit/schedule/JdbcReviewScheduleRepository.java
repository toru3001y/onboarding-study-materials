package com.example.permit.schedule;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** review_schedule を NamedParameterJdbcTemplate で読み書きする（11/24 午後と同じ形）。 */
@Repository
public class JdbcReviewScheduleRepository implements ReviewScheduleRepository {

    private static final RowMapper<ReviewSchedule> ROW_MAPPER = (rs, rowNum) -> new ReviewSchedule(
            rs.getInt("id"),
            rs.getString("reviewer"),
            rs.getObject("review_date", java.time.LocalDate.class),
            ScheduleStatus.valueOf(rs.getString("status")));

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcReviewScheduleRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ReviewSchedule> findById(int id) {
        List<ReviewSchedule> rows = jdbc.query("""
                SELECT id, reviewer, review_date, status
                  FROM review_schedule
                 WHERE id = :id
                """, Map.of("id", id), ROW_MAPPER);
        return rows.stream().findFirst();
    }

    @Override
    public List<ReviewSchedule> findActive() {
        return jdbc.query("""
                SELECT id, reviewer, review_date, status
                  FROM review_schedule
                 WHERE status IN ('PLANNED', 'CONFIRMED')
                 ORDER BY review_date, id
                """, Map.of(), ROW_MAPPER);
    }

    @Override
    public int updateStatus(int id, ScheduleStatus from, ScheduleStatus to) {
        return jdbc.update("""
                UPDATE review_schedule
                   SET status = :to
                 WHERE id = :id
                   AND status = :from
                """, Map.of("id", id, "from", from.name(), "to", to.name()));
    }
}
