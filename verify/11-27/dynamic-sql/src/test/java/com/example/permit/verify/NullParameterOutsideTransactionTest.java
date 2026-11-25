package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * 資料1節：(:status IS NULL OR status = :status) に、型を指定しない null を渡す（トランザクションの外）。
 * PitfallTest の [1-7] はトランザクションの中なので、最初の失敗のあとが 25P02 になる。ここでは、その外で何が起きるかを見る。
 * データは使わない（テーブルは空）。
 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
class NullParameterOutsideTransactionTest {

    @Autowired
    NamedParameterJdbcTemplate named;

    @Test
    void 型を指定しないnull_トランザクションの外() {
        String sql = "SELECT count(*) FROM review_schedule WHERE (:status IS NULL OR status = :status)";
        DataAccessException e = assertThrows(DataAccessException.class,
                () -> named.queryForObject(sql, new MapSqlParameterSource("status", null), Long.class));
        System.out.println("[1-7b] untyped null (no transaction) -> " + e.getClass().getName() + ": " + e.getMessage());
    }
}
