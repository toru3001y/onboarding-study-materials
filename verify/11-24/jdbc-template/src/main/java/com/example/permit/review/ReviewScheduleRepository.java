package com.example.permit.review;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** review_schedule を NamedParameterJdbcTemplate で読み書きする。 */
@Repository
public class ReviewScheduleRepository {

    /** 1行を ReviewSchedule にする。query と queryForObject の両方で使い回す。 */
    static final RowMapper<ReviewSchedule> ROW_MAPPER = (rs, rowNum) -> new ReviewSchedule(
            rs.getInt("id"),
            rs.getString("reviewer"),
            rs.getObject("review_date", LocalDate.class),
            rs.getString("status"));

    private final NamedParameterJdbcTemplate jdbc;

    public ReviewScheduleRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 主キーで1件。0件なら空の Optional（queryForObject は0件で例外になるため、query で受ける）。 */
    public Optional<ReviewSchedule> findById(int id) {
        List<ReviewSchedule> rows = jdbc.query(
                "SELECT id, reviewer, review_date, status FROM review_schedule WHERE id = :id",
                new MapSqlParameterSource("id", id),
                ROW_MAPPER);
        return rows.stream().findFirst();
    }

    /** IN 句にコレクションを渡す。要素の数だけ ? に展開される。 */
    public List<ReviewSchedule> findByIds(Collection<Integer> ids) {
        return jdbc.query(
                "SELECT id, reviewer, review_date, status FROM review_schedule WHERE id IN (:ids) ORDER BY id",
                new MapSqlParameterSource("ids", ids),
                ROW_MAPPER);
    }

    /** 更新した行数を返す。 */
    public int updateStatus(int id, String status) {
        return jdbc.update(
                "UPDATE review_schedule SET status = :status WHERE id = :id",
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("status", status));
    }
}
