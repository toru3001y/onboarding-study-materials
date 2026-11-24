package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.review.ReviewSchedule;
import com.example.permit.review.ReviewScheduleRepository;

/** 資料1・2節：JdbcTemplate と NamedParameterJdbcTemplate。テストのトランザクションの中で動かし、最後にロールバックする。 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
@Sql("data.sql")
class JdbcTemplateBasicsTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ReviewScheduleRepository schedules;

    @Test
    void RowMapperで1行をrecordにする_0件なら空のOptional() {
        Optional<ReviewSchedule> found = schedules.findById(201);
        Optional<ReviewSchedule> notFound = schedules.findById(999);
        System.out.println("[1-1] findById(201) = " + found + ", findById(999) = " + notFound);

        assertEquals(Optional.of(new ReviewSchedule(201, "Sato", LocalDate.of(2026, 12, 7), "SCHEDULED")), found);
        assertEquals(Optional.empty(), notFound);
    }

    @Test
    void queryForObjectは0件だとEmptyResultDataAccessException() {
        EmptyResultDataAccessException e = assertThrows(EmptyResultDataAccessException.class,
                () -> jdbc.queryForObject("SELECT status FROM review_schedule WHERE id = ?", String.class, 999));
        System.out.println("[1-2] " + e.getClass().getName() + ": " + e.getMessage());
    }

    @Test
    void queryForObjectは2件以上だとIncorrectResultSizeDataAccessException() {
        IncorrectResultSizeDataAccessException e = assertThrows(IncorrectResultSizeDataAccessException.class,
                () -> jdbc.queryForObject("SELECT id FROM review_schedule WHERE reviewer = ?", Integer.class, "Sato"));
        System.out.println("[1-3] " + e.getClass().getName() + ": " + e.getMessage()
                + " (expected=" + e.getExpectedSize() + ", actual=" + e.getActualSize() + ")");
    }

    @Test
    void queryForObjectは集計の1行なら値を返す() {
        Integer count = jdbc.queryForObject("SELECT count(*) FROM review_schedule WHERE status = ?", Integer.class,
                "NO_SUCH_STATUS");
        System.out.println("[1-4] count(*) = " + count);
        assertEquals(0, count);
    }

    @Test
    void updateは更新した行数を返す() {
        int updated = schedules.updateStatus(201, "CANCELLED");
        int notFound = schedules.updateStatus(999, "CANCELLED");
        System.out.println("[1-5] updateStatus(201) = " + updated + ", updateStatus(999) = " + notFound);
        assertEquals(1, updated);
        assertEquals(0, notFound);
    }

    @Test
    void IN句にリストを渡すと要素の数だけプレースホルダに展開される() {
        List<ReviewSchedule> rows = schedules.findByIds(List.of(201, 203));
        System.out.println("[2-1] findByIds([201, 203]) = " + rows);
        assertEquals(List.of(201, 203), rows.stream().map(ReviewSchedule::id).toList());
    }

    @Test
    void IN句に空のリストを渡すとSQLの構文エラーになる() {
        BadSqlGrammarException e = assertThrows(BadSqlGrammarException.class, () -> schedules.findByIds(List.of()));
        System.out.println("[2-2] " + e.getClass().getName() + ": " + e.getMessage());
    }
}
