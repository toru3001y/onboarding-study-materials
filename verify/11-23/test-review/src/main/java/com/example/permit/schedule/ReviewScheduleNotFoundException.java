package com.example.permit.schedule;

/** 指定した id の審査予定がない。 */
public class ReviewScheduleNotFoundException extends ReviewScheduleException {

    public ReviewScheduleNotFoundException(long scheduleId) {
        super("審査予定がありません: " + scheduleId);
    }
}
