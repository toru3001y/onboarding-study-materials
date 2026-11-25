package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleSearchRepository;
import com.example.permit.schedule.ScheduleSearchCondition;

/** 資料2節：LIKE のエスケープ。入力をそのまま %…% で囲んだ場合と、エスケープした場合を比べる。 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
// data.sql は日本語を含むので、文字コードを指定する（指定しないと、テストの JVM の既定の MS932 で読まれた）
@Sql(scripts = "data.sql", config = @SqlConfig(encoding = "UTF-8"))
class LikeTest {

    @Autowired
    ReviewScheduleSearchRepository repository;

    @Autowired
    NamedParameterJdbcTemplate jdbc;

    @ParameterizedTest(name = "[2-1] keyword={0}")
    @CsvSource(delimiter = '|', value = {
            "鈴木  | 2 3                        | 2 3",
            "_     | 1 2 3 4 5 6 7 8 9 10 11 12 | 2",
            "%     | 1 2 3 4 5 6 7 8 9 10 11 12 | 5",
            "\\    | ''                         | 7",
            "鈴木_ | 2 3                        | 2",
    })
    void エスケープしない場合とした場合(String keyword, String expectedRaw, String expectedEscaped) {
        List<Integer> raw = jdbc.queryForList(
                "SELECT id FROM review_schedule WHERE reviewer LIKE :p ORDER BY id",
                Map.of("p", "%" + keyword + "%"), Integer.class);
        List<Integer> escaped = repository.search(new ScheduleSearchCondition(null, null, null, keyword, 1, 100))
                .items().stream().map(ReviewSchedule::id).sorted().collect(Collectors.toList());
        System.out.println("[2-1] keyword=" + keyword + " raw=" + raw + " escaped=" + escaped);
        assertEquals(expectedRaw.isBlank() ? "" : expectedRaw, join(raw));
        assertEquals(expectedEscaped, join(escaped));
    }

    static String join(List<Integer> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(" "));
    }
}
