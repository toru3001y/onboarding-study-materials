package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;

import org.junit.jupiter.api.Test;

class ScheduleStatusRuleTest {

    private final ScheduleStatusRule rule = new ScheduleStatusRule();

    @Test
    void A_次に移れる状態() {
        assertEquals(EnumSet.of(ScheduleStatus.CONFIRMED), rule.nextStatuses(ScheduleStatus.PLANNED));
        assertEquals(EnumSet.of(ScheduleStatus.DONE), rule.nextStatuses(ScheduleStatus.CONFIRMED));
        assertTrue(rule.nextStatuses(ScheduleStatus.DONE).isEmpty());
    }

    @Test
    void B_並び順() {
        assertEquals(0, rule.displayOrder(ScheduleStatus.CONFIRMED));
        assertEquals(1, rule.displayOrder(ScheduleStatus.PLANNED));
        assertEquals(9, rule.displayOrder(ScheduleStatus.DONE));
    }

    @Test
    void C_表示色() {
        assertEquals("blue", rule.badgeColor(ScheduleStatus.PLANNED));
        assertEquals("green", rule.badgeColor(ScheduleStatus.CONFIRMED));
        assertEquals("gray", rule.badgeColor(ScheduleStatus.DONE));
    }

    @Test
    void D_審査員を変えてよいか() {
        assertTrue(rule.isReviewerChangeable(ScheduleStatus.PLANNED));
        assertFalse(rule.isReviewerChangeable(ScheduleStatus.CONFIRMED));
        assertFalse(rule.isReviewerChangeable(ScheduleStatus.DONE));
    }

    /** 定数を足したあとの値を記録する（scenario の step2 で、足した定数がどう扱われるかをログで見る）。 */
    @Test
    void すべての定数の値を出力する() {
        for (ScheduleStatus s : ScheduleStatus.values()) {
            System.out.println("[rule] " + s + ": next=" + rule.nextStatuses(s) + ", order=" + rule.displayOrder(s)
                    + ", color=" + rule.badgeColor(s) + ", reviewerChangeable=" + rule.isReviewerChangeable(s));
        }
    }
}
