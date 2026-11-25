package com.example.loan;

import java.time.Clock;
import java.time.LocalDate;

/** 備品の返却期限の計算。資料の例の題材（演習の「申請日・審査期限」とは別の題材）。 */
public final class DueDates {

    private DueDates() {
    }

    /** 貸出日から1か月後が返却期限。月末をまたぐと、その月の最終日に丸められる。 */
    public static LocalDate monthlyDue(LocalDate loanedOn) {
        return loanedOn.plusMonths(1);
    }

    /** 今日が返却期限を過ぎているか。今日は Clock から取る（テストで日付を固定できる）。 */
    public static boolean isOverdue(LocalDate due, Clock clock) {
        return LocalDate.now(clock).isAfter(due);
    }
}
