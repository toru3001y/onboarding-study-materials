package com.example.loan.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.example.loan.DueDates;

/** 11/11 午後の資料の実測。[n-m] は資料の節の番号。 */
class JavaTimeTest {

    static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    // ---- 1. 型の使い分け ----

    @Test
    void 同じ時点を各型で表す() {
        Instant instant = Instant.parse("2026-11-11T01:00:00Z");
        OffsetDateTime offset = instant.atOffset(ZoneOffset.ofHours(9));
        ZonedDateTime zoned = instant.atZone(TOKYO);
        LocalDateTime local = zoned.toLocalDateTime();
        LocalDate date = zoned.toLocalDate();
        System.out.println("[1-1] Instant        = " + instant);
        System.out.println("[1-1] OffsetDateTime = " + offset);
        System.out.println("[1-1] ZonedDateTime  = " + zoned);
        System.out.println("[1-1] LocalDateTime  = " + local);
        System.out.println("[1-1] LocalDate      = " + date);
        assertEquals(instant, offset.toInstant());
        assertEquals(instant, zoned.toInstant());
    }

    @Test
    void LocalDateTimeは時差がないと時点にならない() {
        LocalDateTime local = LocalDateTime.of(2026, 11, 11, 10, 0);
        Instant asTokyo = local.toInstant(ZoneOffset.ofHours(9));
        Instant asUtc = local.toInstant(ZoneOffset.UTC);
        System.out.println("[1-2] " + local + " を +09:00 とみなす -> " + asTokyo + "、UTC とみなす -> " + asUtc
                + "、差 " + ChronoUnit.HOURS.between(asTokyo, asUtc) + " 時間");
    }

    @Test
    void 夏時間のある地域でOffsetDateTimeとZonedDateTimeの違い() {
        ZoneId newYork = ZoneId.of("America/New_York");
        ZonedDateTime zoned = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, newYork);
        OffsetDateTime offset = zoned.toOffsetDateTime();
        System.out.println("[1-3] ZonedDateTime  " + zoned + " の1時間後 -> " + zoned.plusHours(1));
        System.out.println("[1-3] OffsetDateTime " + offset + " の1時間後 -> " + offset.plusHours(1));
    }

    @Test
    void 東京のタイムゾーンに今後の夏時間の切り替えがあるか() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        System.out.println("[1-4] Asia/Tokyo の " + from + " 以降の次の切り替え = " + TOKYO.getRules().nextTransition(from)
                + "、直前の切り替え = " + TOKYO.getRules().previousTransition(from)
                + "（tzdata のバージョンは JDK に含まれるもの）");
        System.out.println("[1-4] America/New_York の " + from + " 以降の次の切り替え = "
                + ZoneId.of("America/New_York").getRules().nextTransition(from));
    }

    /** 資料の確認問題 Q1-1 の答え合わせ。 */
    @Test
    void 確認問題Q1_1_UTCの時点をLocalDateTimeにする() {
        Instant instant = Instant.parse("2026-11-11T01:00:00Z");
        System.out.println("[Q1-1] LocalDateTime.ofInstant(instant, UTC) = " + LocalDateTime.ofInstant(instant, ZoneOffset.UTC)
                + "、atZone(Asia/Tokyo).toLocalDateTime() = " + instant.atZone(TOKYO).toLocalDateTime());
    }

    /** 資料の確認問題 Q3-1・Q4-2 の答え合わせ。 */
    @Test
    void 確認問題Q3_1とQ4_2() {
        LocalDate loanedOn = LocalDate.of(2026, 1, 31);
        LocalDate today = LocalDate.of(2026, 3, 5);
        Period p = Period.between(loanedOn, today);
        System.out.println("[Q3-1] Period.between(2026-01-31, 2026-03-05) = " + p + "、getDays() = " + p.getDays()
                + "、DAYS.between = " + ChronoUnit.DAYS.between(loanedOn, today));
        assertEquals(5, p.getDays());
        assertEquals(33, ChronoUnit.DAYS.between(loanedOn, today));
        System.out.println("[Q4-2] ofPattern(\"uuuu/MM/dd\") 2026/11/31 -> "
                + parseOrError("2026/11/31", DateTimeFormatter.ofPattern("uuuu/MM/dd"))
                + "、yyyy/MM/dd STRICT 2026/11/30 -> "
                + parseOrError("2026/11/30", DateTimeFormatter.ofPattern("yyyy/MM/dd").withResolverStyle(ResolverStyle.STRICT)));
    }

    // ---- 2. 月末・うるう年 ----

    @ParameterizedTest(name = "[2-1] {0} + {1}か月 = {2}")
    @CsvSource({
            "2026-01-31, 1, 2026-02-28",
            "2028-01-31, 1, 2028-02-29",
            "2026-03-31, 1, 2026-04-30",
            "2026-01-30, 1, 2026-02-28",
            "2026-02-28, 1, 2026-03-28",
            "2026-01-31, 2, 2026-03-31",
            "2026-12-31, 2, 2027-02-28",
    })
    void plusMonthsの月末の丸め(LocalDate from, long months, LocalDate expected) {
        LocalDate actual = from.plusMonths(months);
        System.out.println("[2-1] " + from + " plusMonths(" + months + ") = " + actual);
        assertEquals(expected, actual);
    }

    @Test
    void 一か月ずつ足すと月末からずれていく() {
        LocalDate start = LocalDate.of(2026, 1, 31);
        LocalDate stepByStep = start.plusMonths(1).plusMonths(1);
        LocalDate atOnce = start.plusMonths(2);
        System.out.println("[2-2] 2026-01-31 plusMonths(1).plusMonths(1) = " + stepByStep + "、plusMonths(2) = " + atOnce);
        assertEquals(LocalDate.of(2026, 3, 28), stepByStep);
        assertEquals(LocalDate.of(2026, 3, 31), atOnce);
    }

    @Test
    void うるう日とplusYears() {
        LocalDate leapDay = LocalDate.of(2028, 2, 29);
        System.out.println("[2-3] 2028-02-29 plusYears(1) = " + leapDay.plusYears(1) + "、plusYears(4) = " + leapDay.plusYears(4)
                + "、minusYears(1) = " + leapDay.minusYears(1));
        System.out.println("[2-3] isLeapYear: 2026=" + LocalDate.of(2026, 1, 1).isLeapYear()
                + ", 2028=" + LocalDate.of(2028, 1, 1).isLeapYear()
                + ", 2100=" + LocalDate.of(2100, 1, 1).isLeapYear()
                + ", 2000=" + LocalDate.of(2000, 1, 1).isLeapYear());
        DateTimeException e = assertThrows(DateTimeException.class, () -> LocalDate.of(2026, 2, 29));
        System.out.println("[2-3] LocalDate.of(2026, 2, 29) -> " + e.getClass().getName() + ": " + e.getMessage());
    }

    @Test
    void 月末日を求める() {
        LocalDate d = LocalDate.of(2028, 2, 10);
        System.out.println("[2-4] 2028-02-10 の月末 = " + d.with(TemporalAdjusters.lastDayOfMonth())
                + "、lengthOfMonth() = " + d.lengthOfMonth()
                + "、withDayOfMonth(d.lengthOfMonth()) = " + d.withDayOfMonth(d.lengthOfMonth()));
    }

    @Test
    void 返却期限の例() {
        System.out.println("[2-5] monthlyDue(2026-01-31) = " + DueDates.monthlyDue(LocalDate.of(2026, 1, 31))
                + "、monthlyDue(2028-01-31) = " + DueDates.monthlyDue(LocalDate.of(2028, 1, 31)));
    }

    // ---- 3. 期間 ----

    @ParameterizedTest(name = "[3-1] {0} -> {1}")
    @CsvSource({
            "2026-01-31, 2026-03-01",
            "2026-01-15, 2027-03-18",
            "2026-11-01, 2026-11-15",
            "2026-11-01, 2026-11-01",
            "2026-11-15, 2026-11-01",
    })
    void PeriodとChronoUnitの違い(LocalDate start, LocalDate end) {
        Period p = Period.between(start, end);
        long days = ChronoUnit.DAYS.between(start, end);
        long months = ChronoUnit.MONTHS.between(start, end);
        System.out.println("[3-1] " + start + " -> " + end + "：Period=" + p + "（getDays()=" + p.getDays()
                + "）、DAYS.between=" + days + "、MONTHS.between=" + months);
    }

    // ---- 4. DateTimeFormatter ----

    @Test
    void 存在しない日付をResolverStyleごとに解析する() {
        String text = "2026/02/30";
        DateTimeFormatter smart = DateTimeFormatter.ofPattern("uuuu/MM/dd");
        System.out.println("[4-1] ofPattern(\"uuuu/MM/dd\") の既定の ResolverStyle = " + smart.getResolverStyle());
        System.out.println("[4-1] SMART   " + text + " -> " + LocalDate.parse(text, smart));
        System.out.println("[4-1] LENIENT " + text + " -> " + LocalDate.parse(text, smart.withResolverStyle(ResolverStyle.LENIENT)));
        DateTimeParseException e = assertThrows(DateTimeParseException.class,
                () -> LocalDate.parse(text, smart.withResolverStyle(ResolverStyle.STRICT)));
        System.out.println("[4-1] STRICT  " + text + " -> " + e.getClass().getName() + ": " + e.getMessage());
        System.out.println("[4-1] SMART   2026/02/32 -> " + parseOrError("2026/02/32", smart));
        System.out.println("[4-1] LocalDate.parse(\"2026-02-30\")（ISO_LOCAL_DATE） -> " + parseOrError("2026-02-30", DateTimeFormatter.ISO_LOCAL_DATE));
    }

    static String parseOrError(String text, DateTimeFormatter f) {
        try {
            return String.valueOf(LocalDate.parse(text, f));
        } catch (DateTimeParseException e) {
            return e.getClass().getName() + ": " + e.getMessage();
        }
    }

    @Test
    void yyyyとuuuuをSTRICTで使う() {
        String text = "2026/02/28";
        DateTimeFormatter yyyy = DateTimeFormatter.ofPattern("yyyy/MM/dd").withResolverStyle(ResolverStyle.STRICT);
        DateTimeFormatter uuuu = DateTimeFormatter.ofPattern("uuuu/MM/dd").withResolverStyle(ResolverStyle.STRICT);
        System.out.println("[4-2] yyyy/MM/dd STRICT " + text + " -> " + parseOrError(text, yyyy));
        System.out.println("[4-2] uuuu/MM/dd STRICT " + text + " -> " + parseOrError(text, uuuu));
        System.out.println("[4-2] yyyy/MM/dd SMART  " + text + " -> " + parseOrError(text, DateTimeFormatter.ofPattern("yyyy/MM/dd")));
        assertThrows(DateTimeParseException.class, () -> LocalDate.parse(text, yyyy));
    }

    @Test
    void 桁数の指定() {
        DateTimeFormatter twoDigits = DateTimeFormatter.ofPattern("uuuu/MM/dd");
        DateTimeFormatter oneDigit = DateTimeFormatter.ofPattern("uuuu/M/d");
        System.out.println("[4-3] uuuu/MM/dd: 2026/02/03 -> " + parseOrError("2026/02/03", twoDigits)
                + "、2026/2/3 -> " + parseOrError("2026/2/3", twoDigits));
        System.out.println("[4-3] uuuu/M/d  : 2026/02/03 -> " + parseOrError("2026/02/03", oneDigit)
                + "、2026/2/3 -> " + parseOrError("2026/2/3", oneDigit));
        System.out.println("[4-3] format 2026-02-03: uuuu/MM/dd -> " + LocalDate.of(2026, 2, 3).format(twoDigits)
                + "、uuuu/M/d -> " + LocalDate.of(2026, 2, 3).format(oneDigit));
    }

    @Test
    void 曜日はロケールで変わる() {
        LocalDate d = LocalDate.of(2026, 11, 11);
        System.out.println("[4-4] 既定のロケール = " + Locale.getDefault() + "、Locale.getDefault(FORMAT) = "
                + Locale.getDefault(Locale.Category.FORMAT));
        System.out.println("[4-4] ofPattern(\"uuuu年M月d日(E)\") 既定 -> " + d.format(DateTimeFormatter.ofPattern("uuuu年M月d日(E)")));
        System.out.println("[4-4] Locale.JAPAN -> " + d.format(DateTimeFormatter.ofPattern("uuuu年M月d日(E)", Locale.JAPAN)));
        System.out.println("[4-4] Locale.US    -> " + d.format(DateTimeFormatter.ofPattern("uuuu年M月d日(E)", Locale.US)));
    }

    // ---- 5. 間違えやすい点 ----

    @Test
    void 戻り値を捨てると日付は変わらない() {
        LocalDate due = LocalDate.of(2026, 11, 11);
        due.plusDays(7);
        LocalDate extended = due.plusDays(7);
        System.out.println("[5-1] due.plusDays(7) の戻り値を捨てたあとの due = " + due + "、戻り値 = " + extended);
        assertEquals(LocalDate.of(2026, 11, 11), due);
    }

    @Test
    void LocalDateTimeに時差を付ける() {
        LocalDateTime local = LocalDateTime.of(2026, 11, 11, 10, 0);
        OffsetDateTime byOffset = local.atOffset(ZoneOffset.ofHours(9));
        OffsetDateTime byZone = local.atZone(TOKYO).toOffsetDateTime();
        System.out.println("[5-2] atOffset(+09:00) = " + byOffset + "、atZone(Asia/Tokyo).toOffsetDateTime() = " + byZone);
        assertEquals(byOffset, byZone);
    }

    @Test
    void 今日の日付はタイムゾーンで変わる() {
        Instant instant = Instant.parse("2026-11-10T15:30:00Z");
        LocalDate tokyo = LocalDate.now(Clock.fixed(instant, TOKYO));
        LocalDate utc = LocalDate.now(Clock.fixed(instant, ZoneOffset.UTC));
        System.out.println("[5-3] " + instant + " の今日：Asia/Tokyo = " + tokyo + "、UTC = " + utc
                + "（このテストの JVM の既定のタイムゾーン = " + ZoneId.systemDefault() + "）");
        LocalDate due = LocalDate.of(2026, 11, 10);
        boolean overdueTokyo = DueDates.isOverdue(due, Clock.fixed(instant, TOKYO));
        boolean overdueUtc = DueDates.isOverdue(due, Clock.fixed(instant, ZoneOffset.UTC));
        System.out.println("[5-3] 期限 " + due + " を過ぎたか：Asia/Tokyo = " + overdueTokyo + "、UTC = " + overdueUtc);
        assertTrue(overdueTokyo);
        assertFalse(overdueUtc);
    }
}
