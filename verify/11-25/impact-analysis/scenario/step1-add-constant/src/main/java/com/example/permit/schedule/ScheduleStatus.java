package com.example.permit.schedule;

/** 審査予定の状態。DB の review_schedule.status には name() の文字列を入れる。 */
public enum ScheduleStatus {
    /** 予定（審査員と日付が決まった） */
    PLANNED,
    /** 確定（申請者に通知した） */
    CONFIRMED,
    /** 完了（審査が終わった） */
    DONE,
    /** 取り消し（審査を行わない） */
    CANCELLED
}
