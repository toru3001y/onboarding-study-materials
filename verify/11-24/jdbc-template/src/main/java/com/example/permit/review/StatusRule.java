package com.example.permit.review;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 状態を変えてよいかの確認。verifyChangeable は呼び出し元のトランザクションに参加する（既定の REQUIRED）。 */
@Component
public class StatusRule {

    private final ReviewScheduleRepository schedules;

    public StatusRule(ReviewScheduleRepository schedules) {
        this.schedules = schedules;
    }

    /** 完了済み（DONE）の審査予定は変えられない。 */
    @Transactional
    public void verifyChangeable(int id) {
        verify(id);
    }

    /** 上と同じ確認を、呼び出し元とは別のトランザクション（REQUIRES_NEW）で行う。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void verifyChangeableInNewTransaction(int id) {
        verify(id);
    }

    private void verify(int id) {
        ReviewSchedule schedule = schedules.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("審査予定がありません: " + id));
        if ("DONE".equals(schedule.status())) {
            throw new IllegalStateException("完了済みの審査予定は変えられません: " + id);
        }
    }
}
