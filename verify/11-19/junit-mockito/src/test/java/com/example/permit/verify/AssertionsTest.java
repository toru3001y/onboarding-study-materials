package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;
import org.opentest4j.MultipleFailuresError;

import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.Reservation;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewScheduleException;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewerCalendarGateway;

/**
 * assertThrows・assertThrowsExactly・assertAll の振る舞い。
 * 失敗したときのメッセージを見たいテストは、外側の assertThrows で AssertionFailedError を受け止めて表示する
 * （このクラスのテストはすべて成功する）。
 */
class AssertionsTest {

    /** 今日を 2026-11-19（木）に固定する。 */
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-19T00:00:00Z"), ZoneId.of("Asia/Tokyo"));

    /** この節では予定表を使わないので、呼ばれたら分かるようにしておく。 */
    static final ReviewerCalendarGateway NO_GATEWAY = new ReviewerCalendarGateway() {
        @Override
        public List<String> findAvailableReviewers(LocalDate date, ReviewKind kind) {
            throw new AssertionError("呼ばれないはず");
        }

        @Override
        public void reserve(Reservation reservation) {
            throw new AssertionError("呼ばれないはず");
        }
    };

    private final ReviewSchedulePlanner planner = new ReviewSchedulePlanner(NO_GATEWAY, CLOCK);

    static void show(String label, Object value) {
        System.out.println("[assert] " + label + " -> " + value);
    }

    @Test
    void assertThrowsは投げられた例外を返す() {
        InvalidReviewDateException e = assertThrows(InvalidReviewDateException.class,
                () -> planner.plan(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT));

        // 例外の「種類」だけでなく「中身」まで確かめる
        assertEquals(InvalidReviewDateException.Reason.TOO_EARLY, e.getReason());
        assertEquals(LocalDate.of(2026, 11, 20), e.getLimit());
        assertEquals("審査日が早すぎます: 2026-11-19（最短 2026-11-20）", e.getMessage());
        show("assertThrows の戻り値", e.getClass().getName() + ": " + e.getMessage());
    }

    @Test
    void assertThrowsは子クラスの例外でも通る() {
        ReviewScheduleException e = assertThrows(ReviewScheduleException.class,
                () -> planner.plan(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT));
        show("assertThrows(ReviewScheduleException.class) で受け取った例外のクラス", e.getClass().getName());
    }

    @Test
    void assertThrowsExactlyは子クラスの例外だと失敗する() {
        AssertionFailedError failure = assertThrows(AssertionFailedError.class,
                () -> assertThrowsExactly(ReviewScheduleException.class,
                        () -> planner.plan(LocalDate.of(2026, 11, 19), ReviewKind.DOCUMENT)));
        show("assertThrowsExactly の失敗メッセージ", failure.getMessage());
    }

    @Test
    void 例外が投げられなければassertThrowsは失敗する() {
        AssertionFailedError failure = assertThrows(AssertionFailedError.class,
                () -> assertThrows(InvalidReviewDateException.class, () -> "例外を投げない処理".length()));
        show("例外が出なかったときの失敗メッセージ", failure.getMessage());
    }

    @Test
    void 違う種類の例外ならassertThrowsは失敗する() {
        AssertionFailedError failure = assertThrows(AssertionFailedError.class,
                () -> assertThrows(InvalidReviewDateException.class, () -> planner.plan(null, ReviewKind.DOCUMENT)));
        show("違う種類の例外だったときの失敗メッセージ", failure.getMessage());
        show("その cause", failure.getCause());
    }

    @Test
    void tryとcatchで書くと例外が出なくても通ってしまう() {
        boolean caught = false;
        try {
            "例外を投げない処理".length();
        } catch (InvalidReviewDateException e) {
            caught = true;
            assertEquals(InvalidReviewDateException.Reason.TOO_EARLY, e.getReason());
        }
        // fail() を書き忘れると、ここまで来てテストは成功する
        show("try/catch で書いたテストは、例外が出なかったのに成功した。caught", caught);
    }

    @Test
    void assertAllはすべての失敗をまとめて報告する() {
        MultipleFailuresError failure = assertThrows(MultipleFailuresError.class, () -> assertAll("予約",
                () -> assertEquals("R-01", "R-02", "担当者"),
                () -> assertEquals(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20), "審査日"),
                () -> assertEquals(ReviewKind.DOCUMENT, ReviewKind.ONSITE, "種類")));
        show("assertAll の失敗メッセージ", failure.getMessage());
        show("失敗の件数", failure.getFailures().size());
    }

    @Test
    void assertEqualsを並べると最初の失敗で止まる() {
        List<String> reached = new ArrayList<>();
        AssertionFailedError failure = assertThrows(AssertionFailedError.class, () -> {
            reached.add("担当者");
            assertEquals("R-01", "R-02", "担当者");
            reached.add("種類");
            assertEquals(ReviewKind.DOCUMENT, ReviewKind.ONSITE, "種類");
        });
        show("assertEquals を並べたときの失敗メッセージ", failure.getMessage());
        show("実行された assert", reached);
    }
}
