package com.example.permit.review;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 審査予定の状態を変え、履歴を1行足す。2つのテーブルの更新を1つのトランザクションにまとめる。 */
@Service
public class ReviewScheduleService {

    private final ReviewScheduleRepository schedules;
    private final ReviewScheduleEventRepository events;
    private final ReviewNotifier notifier;
    private final StatusRule rule;
    private final OperationLogService operationLog;

    public ReviewScheduleService(ReviewScheduleRepository schedules, ReviewScheduleEventRepository events,
            ReviewNotifier notifier, StatusRule rule, OperationLogService operationLog) {
        this.schedules = schedules;
        this.events = events;
        this.notifier = notifier;
        this.rule = rule;
        this.operationLog = operationLog;
    }

    /** 状態の UPDATE と履歴の INSERT。履歴の INSERT が失敗すれば、UPDATE も戻る。 */
    @Transactional
    public void changeStatus(int id, String status, String note) {
        updateAndAddEvent(id, status, note);
    }

    /** 2つのテーブルを更新したあと、通知する。通知の失敗は検査例外（既定ではロールバックしない）。 */
    @Transactional
    public void changeStatusAndNotify(int id, String status, String note) throws NotifyException {
        updateAndAddEvent(id, status, note);
        notifier.notifyChanged(id, status);
    }

    /** 上と同じ。rollbackFor で、検査例外でもロールバックする。 */
    @Transactional(rollbackFor = NotifyException.class)
    public void changeStatusAndNotifyRollbackFor(int id, String status, String note) throws NotifyException {
        updateAndAddEvent(id, status, note);
        notifier.notifyChanged(id, status);
    }

    /**
     * 悪い例：内側（REQUIRED）の確認が例外を投げても、catch して続ける。
     * 内側が失敗した時点で、トランザクション全体がロールバックのみ（rollback-only）になっている。
     */
    @Transactional
    public void changeStatusIgnoringRuleViolation(int id, String status) {
        try {
            rule.verifyChangeable(id);
        } catch (IllegalStateException e) {
            // 確認の失敗を無視して続ける（悪い例）
        }
        updateAndAddEvent(id, status, null);
    }

    /** 上と同じ形。ただし、確認を REQUIRES_NEW で行う。内側の失敗は、外側のトランザクションに印を付けない。 */
    @Transactional
    public void changeStatusIgnoringRuleViolationInNewTransaction(int id, String status) {
        try {
            rule.verifyChangeableInNewTransaction(id);
        } catch (IllegalStateException e) {
            // 確認の失敗を無視して続ける
        }
        updateAndAddEvent(id, status, null);
    }

    /** 操作の記録（REQUIRES_NEW）を書いてから、2つのテーブルを更新する。 */
    @Transactional
    public void changeStatusWithOperationLog(int id, String status, String note) {
        operationLog.record(id, "CHANGE_STATUS " + status);
        updateAndAddEvent(id, status, note);
    }

    private void updateAndAddEvent(int id, String status, String note) {
        if (schedules.updateStatus(id, status) != 1) {
            throw new IllegalArgumentException("審査予定がありません: " + id);
        }
        events.insert(id, status, note);
    }
}
