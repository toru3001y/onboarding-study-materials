package com.example.permit.review;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 操作の記録。呼び出し元のトランザクションとは別に、すぐコミットする（REQUIRES_NEW）。 */
@Service
public class OperationLogService {

    private final NamedParameterJdbcTemplate jdbc;

    public OperationLogService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(int scheduleId, String operation) {
        jdbc.update(
                "INSERT INTO review_operation_log (schedule_id, operation) VALUES (:scheduleId, :operation)",
                new MapSqlParameterSource()
                        .addValue("scheduleId", scheduleId)
                        .addValue("operation", operation));
    }
}
