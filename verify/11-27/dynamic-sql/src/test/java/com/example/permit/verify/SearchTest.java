package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.schedule.PageResult;
import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleSearchRepository;
import com.example.permit.schedule.ScheduleSearchCondition;

/** 資料1節（条件の組み立て）と3節（ページングと総件数）。 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
// data.sql は日本語を含むので、文字コードを指定する（指定しないと、テストの JVM の既定の MS932 で読まれた）
@Sql(scripts = "data.sql", config = @SqlConfig(encoding = "UTF-8"))
class SearchTest {

    @Autowired
    ReviewScheduleSearchRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    static List<Integer> ids(PageResult<ReviewSchedule> result) {
        return result.items().stream().map(ReviewSchedule::id).collect(Collectors.toList());
    }

    static void print(String no, PageResult<ReviewSchedule> r) {
        System.out.println("[" + no + "] total=" + r.total() + ", page=" + r.page() + "/" + r.totalPages()
                + ", ids=" + ids(r));
    }

    @Test
    void 条件なし_WHEREが付かない() {
        PageResult<ReviewSchedule> r = repository.search(ScheduleSearchCondition.all(1, 5));
        print("1-1", r);
        assertEquals(12, r.total());
        assertEquals(List.of(1, 2, 3, 4, 5), ids(r));
    }

    @Test
    void 全条件() {
        PageResult<ReviewSchedule> r = repository.search(new ScheduleSearchCondition(
                "PLANNED", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), "鈴木", 1, 5));
        print("1-2", r);
        assertEquals(1, r.total());
        assertEquals(List.of(3), ids(r));
    }

    @Test
    void 該当0件_ページのSQLは流さない() {
        PageResult<ReviewSchedule> r = repository.search(new ScheduleSearchCondition(
                "DONE", null, null, "鈴木", 1, 5));
        print("1-3", r);
        assertEquals(0, r.total());
        assertEquals(0, r.totalPages());
        assertEquals(List.of(), ids(r));
    }

    /** 開始日・終了日はどちらも含む（>= と <=）。from > to は0件。 */
    @ParameterizedTest(name = "[1-4] from={0}, to={1} -> {2}")
    @CsvSource(delimiter = '|', nullValues = "null", value = {
            "2026-12-03 | 2026-12-03 | 4 5",
            "2026-12-01 | null       | 1 2 3 4 5 6 7 8 9 10 11 12",
            "null       | 2026-12-01 | 1 2",
            "2026-12-06 | 2026-12-05 | ''",
            "2026-12-09 | 2026-12-09 | ''",
    })
    void 日付の範囲の境界(LocalDate from, LocalDate to, String expected) {
        PageResult<ReviewSchedule> r = repository.search(new ScheduleSearchCondition(null, from, to, null, 1, 100));
        System.out.println("[1-4] from=" + from + ", to=" + to + " -> " + ids(r));
        assertEquals(expected.isBlank() ? "" : expected,
                ids(r).stream().map(String::valueOf).collect(Collectors.joining(" ")));
    }

    /** timestamp の列を「日付」で絞ると、終了日の当日の分が落ちる。 */
    @Test
    void timestampの列を終了日で絞る() {
        List<Integer> le = jdbc.queryForList(
                "SELECT id FROM review_schedule WHERE created_at <= ? ORDER BY id", Integer.class,
                LocalDate.of(2026, 11, 20));
        List<Integer> lt = jdbc.queryForList(
                "SELECT id FROM review_schedule WHERE created_at < ? ORDER BY id", Integer.class,
                LocalDate.of(2026, 11, 20).plusDays(1));
        System.out.println("[1-5] created_at <= 2026-11-20 -> " + le + ", created_at < 2026-11-21 -> " + lt);
        assertEquals(List.of(), le);
        assertEquals(List.of(1, 2), lt);
    }

    @ParameterizedTest(name = "[3-1] page={0}")
    @CsvSource({ "1, 1 2 3 4 5", "2, 6 7 8 9 10", "3, 11 12", "4, ''" })
    void ページング(int page, String expected) {
        PageResult<ReviewSchedule> r = repository.search(ScheduleSearchCondition.all(page, 5));
        print("3-1 page=" + page, r);
        assertEquals(12, r.total());
        assertEquals(3, r.totalPages());
        assertEquals(expected.isBlank() ? "" : expected,
                ids(r).stream().map(String::valueOf).collect(Collectors.joining(" ")));
    }

    /** count(*) OVER () で総件数を一緒に取る形。範囲外のページでは行がないので、総件数もわからない。 */
    @Test
    void ウィンドウ関数で総件数を取る形() {
        String sql = "SELECT id, count(*) OVER () AS total FROM review_schedule"
                + " ORDER BY review_date, id LIMIT ? OFFSET ?";
        List<String> page3 = jdbc.query(sql, (rs, n) -> rs.getInt("id") + ":" + rs.getLong("total"), 5, 10);
        List<String> page4 = jdbc.query(sql, (rs, n) -> rs.getInt("id") + ":" + rs.getLong("total"), 5, 15);
        System.out.println("[3-2] page3 (id:total) = " + page3 + ", page4 = " + page4);
        assertEquals(List.of("11:12", "12:12"), page3);
        assertEquals(List.of(), page4);
    }
}
