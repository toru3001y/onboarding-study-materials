package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Types;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.schedule.ReviewScheduleSearchRepository;
import com.example.permit.schedule.ScheduleSearchCondition;

/** 資料1節（文字列の連結、null のパラメーター）と4節（ORDER BY のない順番）。 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
// data.sql は日本語を含むので、文字コードを指定する（指定しないと、テストの JVM の既定の MS932 で読まれた）
@Sql(scripts = "data.sql", config = @SqlConfig(encoding = "UTF-8"))
class PitfallTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    NamedParameterJdbcTemplate named;

    @Autowired
    ReviewScheduleSearchRepository repository;

    /** 悪い例：入力を SQL の文字列につなぐ。 */
    @Test
    void 入力を文字列でつなぐと条件が書き換わる() {
        String keyword = "x' OR '1'='1' --";
        String sql = "SELECT id FROM review_schedule WHERE status = 'DONE' AND reviewer LIKE '%" + keyword + "%'";
        List<Integer> concatenated = jdbc.queryForList(sql, Integer.class);
        long bound = repository.search(new ScheduleSearchCondition("DONE", null, null, keyword, 1, 100)).total();
        System.out.println("[1-6] concatenated SQL = " + sql);
        System.out.println("[1-6] concatenated -> " + concatenated.size() + " rows, bound -> " + bound + " rows");
        assertEquals(12, concatenated.size());
        assertEquals(0, bound);
    }

    /** (:status IS NULL OR status = :status) の形で、null を渡す。 */
    @Test
    void nullを渡すIS_NULLの形_型を指定しない() {
        MapSqlParameterSource params = new MapSqlParameterSource("status", null);
        String sql = "SELECT count(*) FROM review_schedule WHERE (:status IS NULL OR status = :status)";
        try {
            Long count = named.queryForObject(sql, params, Long.class);
            System.out.println("[1-7] untyped null -> count=" + count);
        } catch (RuntimeException e) {
            System.out.println("[1-7] untyped null -> " + e.getClass().getName() + ": " + e.getMessage());
            Throwable cause = e.getCause();
            if (cause != null) {
                System.out.println("[1-7]   cause: " + cause.getClass().getName() + ": " + cause.getMessage());
            }
        }
    }

    @Test
    void nullを渡すIS_NULLの形_型を指定する() {
        String sql = "SELECT count(*) FROM review_schedule WHERE (:status IS NULL OR status = :status)";
        Long all = named.queryForObject(sql, new MapSqlParameterSource().addValue("status", null, Types.VARCHAR),
                Long.class);
        Long planned = named.queryForObject(sql, new MapSqlParameterSource("status", "PLANNED"), Long.class);
        System.out.println("[1-8] typed null -> count=" + all + ", PLANNED -> count=" + planned);
        assertEquals(12, all);
        assertEquals(7, planned);
    }

    /** ORDER BY のない SELECT … LIMIT 5 の結果が、1行を UPDATE したあとで変わる。 */
    @Test
    void ORDER_BYがないとUPDATEのあとで順番が変わる() {
        String sql = "SELECT id FROM review_schedule LIMIT 5";
        List<Integer> before = jdbc.queryForList(sql, Integer.class);
        jdbc.update("UPDATE review_schedule SET status = 'CONFIRMED' WHERE id = 1");
        List<Integer> after = jdbc.queryForList(sql, Integer.class);
        System.out.println("[4-1] SELECT id ... LIMIT 5 (ORDER BY なし): before=" + before + ", after UPDATE id=1 -> " + after);
    }

    /**
     * 並びのキー（review_date）が同じ行が、ページの境目にあるとき。
     * 1ページ目を読んだあとに UPDATE があり、2ページ目を読むと、同じ行がもう一度出る・出ない行がある。
     */
    @Test
    void 並びのキーが一意でないとページの境目で行が重なる() {
        String sql = "SELECT id FROM review_schedule ORDER BY review_date LIMIT 1 OFFSET ?";
        List<Integer> page1 = jdbc.queryForList(sql, Integer.class, 0);
        jdbc.update("UPDATE review_schedule SET status = 'CONFIRMED' WHERE id = 1");
        List<Integer> page2 = jdbc.queryForList(sql, Integer.class, 1);
        String unique = "SELECT id FROM review_schedule ORDER BY review_date, id LIMIT 1 OFFSET ?";
        List<Integer> uniquePage1 = jdbc.queryForList(unique, Integer.class, 0);
        List<Integer> uniquePage2 = jdbc.queryForList(unique, Integer.class, 1);
        System.out.println("[4-2] ORDER BY review_date: page1=" + page1 + ", (UPDATE id=1), page2=" + page2);
        System.out.println("[4-2] ORDER BY review_date, id: page1=" + uniquePage1 + ", page2=" + uniquePage2);
        assertEquals(List.of(1), uniquePage1);
        assertEquals(List.of(2), uniquePage2);
    }
}
