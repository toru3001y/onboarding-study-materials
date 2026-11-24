package com.example.permit.verify;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.example.permit.schedule.ReviewKind;

/** 引数ソースごとに、どんな値が何回渡されるか。表示名も合わせて出す。 */
class ArgumentSourcesTest {

    static void show(TestInfo info, Object... args) {
        StringBuilder sb = new StringBuilder();
        for (Object a : args) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            if (a == null) {
                sb.append("null");
            } else if (a instanceof String) {
                sb.append('"').append(((String) a).replace("\t", "\\t")).append('"');
            } else {
                sb.append(a).append("（").append(a.getClass().getSimpleName()).append("）");
            }
        }
        System.out.println("[args] " + info.getTestMethod().get().getName() + " " + info.getDisplayName() + " -> " + sb);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 60, 61 })
    void valueSource(int days, TestInfo info) {
        show(info, days);
    }

    @ParameterizedTest
    @CsvSource({
            "apple, banana",
            "apple, ''",
            "apple, ",
            "' apple ', banana",
            " apple , banana",
            "'apple, banana', x"
    })
    void csvSourceの空文字とnull(String first, String second, TestInfo info) {
        show(info, first, second);
    }

    @ParameterizedTest
    @CsvSource(value = { "apple, NIL", "apple, ''" }, nullValues = "NIL")
    void csvSourceのnullValues(String first, String second, TestInfo info) {
        show(info, first, second);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            # 種類,      審査日
            DOCUMENT,   2026-11-20
            INTERVIEW,  2026-11-24
            """)
    void csvSourceのtextBlockと暗黙の型変換(ReviewKind kind, LocalDate date, TestInfo info) {
        show(info, kind, date);
    }

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = { " ", "\t" })
    void nullSourceとemptySource(String text, TestInfo info) {
        show(info, text);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void nullAndEmptySourceでListを受け取る(List<String> list, TestInfo info) {
        show(info, list);
    }

    @ParameterizedTest
    @EnumSource(ReviewKind.class)
    void enumSourceの全部(ReviewKind kind, TestInfo info) {
        show(info, kind);
    }

    @ParameterizedTest
    @EnumSource(value = DayOfWeek.class, names = { "SATURDAY", "SUNDAY" })
    void enumSourceの名前指定(DayOfWeek dow, TestInfo info) {
        show(info, dow);
    }

    @ParameterizedTest
    @EnumSource(value = DayOfWeek.class, names = { "SATURDAY", "SUNDAY" }, mode = EnumSource.Mode.EXCLUDE)
    void enumSourceの除外(DayOfWeek dow, TestInfo info) {
        show(info, dow);
    }

    static Stream<Arguments> 境界の日付() {
        LocalDate today = LocalDate.of(2026, 11, 19);
        return Stream.of(
                Arguments.of(ReviewKind.DOCUMENT, today.plusDays(1)),
                Arguments.of(ReviewKind.INTERVIEW, today.plusDays(5)),
                Arguments.of(ReviewKind.ONSITE, today.plusDays(7)));
    }

    @ParameterizedTest
    @MethodSource("境界の日付")
    void methodSource(ReviewKind kind, LocalDate date, TestInfo info) {
        show(info, kind, date);
    }

    @ParameterizedTest(name = "{index}: {0} は {1} から")
    @MethodSource("境界の日付")
    void 表示名を指定する(ReviewKind kind, LocalDate date, TestInfo info) {
        show(info, kind, date);
    }
}
