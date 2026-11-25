package com.example.permit.schedule;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * 状態ごとの決まり。
 * enum に定数を足したときにコンパイラが何を知らせるかを比べるため、switch を4つの形で書いている。
 */
@Component
public class ScheduleStatusRule {

    /** 次に移れる状態。[A] switch 式・default なし。 */
    public Set<ScheduleStatus> nextStatuses(ScheduleStatus current) {
        return switch (current) {
            case PLANNED -> EnumSet.of(ScheduleStatus.CONFIRMED, ScheduleStatus.CANCELLED);
            case CONFIRMED -> EnumSet.of(ScheduleStatus.DONE, ScheduleStatus.CANCELLED);
            case DONE, CANCELLED -> EnumSet.noneOf(ScheduleStatus.class);
        };
    }

    /** 一覧での並び順。[B] switch 式・default あり。 */
    public int displayOrder(ScheduleStatus status) {
        return switch (status) {
            case CONFIRMED -> 0;
            case PLANNED -> 1;
            default -> 9;
        };
    }

    /** 画面の表示色。[C] 従来の switch 文・default なし。 */
    public String badgeColor(ScheduleStatus status) {
        String color = "gray";
        switch (status) {
            case PLANNED:
                color = "blue";
                break;
            case CONFIRMED:
                color = "green";
                break;
            case DONE:
                color = "gray";
                break;
        }
        return color;
    }

    /** 審査員を変えてよいか。[D] 従来の switch 文・default あり。 */
    public boolean isReviewerChangeable(ScheduleStatus status) {
        switch (status) {
            case PLANNED:
                return true;
            default:
                return false;
        }
    }
}
