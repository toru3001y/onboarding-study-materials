package com.example.permit.schedule;

import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 審査予定の検索。条件があるときだけ WHERE に足し、値はすべてバインドする。
 * 件数の SQL と、ページの SQL は、同じ WHERE を使う。
 */
@Repository
public class ReviewScheduleSearchRepository {

    private static final RowMapper<ReviewSchedule> ROW_MAPPER = (rs, rowNum) -> new ReviewSchedule(
            rs.getInt("id"),
            rs.getString("reviewer"),
            rs.getObject("review_date", java.time.LocalDate.class),
            rs.getString("status"));

    private final NamedParameterJdbcTemplate jdbc;

    public ReviewScheduleSearchRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public PageResult<ReviewSchedule> search(ScheduleSearchCondition cond) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = where(cond, params);

        Long total = jdbc.queryForObject("SELECT count(*) FROM review_schedule" + where, params, Long.class);
        if (total == null || total == 0) {
            // 0件なら、ページの SQL は流さない
            return new PageResult<>(List.of(), 0, cond.page(), cond.size());
        }

        params.addValue("limit", cond.size());
        params.addValue("offset", cond.offset());
        List<ReviewSchedule> items = jdbc.query(
                "SELECT id, reviewer, review_date, status FROM review_schedule" + where
                        + " ORDER BY review_date, id LIMIT :limit OFFSET :offset",
                params, ROW_MAPPER);
        return new PageResult<>(items, total, cond.page(), cond.size());
    }

    /** 条件のある項目だけを AND でつなぐ。条件が1つもなければ空文字（WHERE を付けない）。 */
    private static String where(ScheduleSearchCondition cond, MapSqlParameterSource params) {
        List<String> conditions = new ArrayList<>();
        if (cond.status() != null) {
            conditions.add("status = :status");
            params.addValue("status", cond.status());
        }
        if (cond.from() != null) {
            conditions.add("review_date >= :from");
            params.addValue("from", cond.from());
        }
        if (cond.to() != null) {
            conditions.add("review_date <= :to");
            params.addValue("to", cond.to());
        }
        if (cond.reviewerKeyword() != null && !cond.reviewerKeyword().isEmpty()) {
            conditions.add("reviewer LIKE :reviewer ESCAPE '\\'");
            params.addValue("reviewer", "%" + LikeEscape.escape(cond.reviewerKeyword()) + "%");
        }
        return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    }
}
