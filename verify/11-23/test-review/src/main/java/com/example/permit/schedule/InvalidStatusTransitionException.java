package com.example.permit.schedule;

/** 今の状態からは、その状態に変えられない。 */
public class InvalidStatusTransitionException extends ReviewScheduleException {

    private final long scheduleId;
    private final ReviewStatus from;
    private final ReviewStatus to;

    public InvalidStatusTransitionException(long scheduleId, ReviewStatus from, ReviewStatus to) {
        super("審査予定 " + scheduleId + " は " + from + " から " + to + " にできません");
        this.scheduleId = scheduleId;
        this.from = from;
        this.to = to;
    }

    public long getScheduleId() {
        return scheduleId;
    }

    public ReviewStatus getFrom() {
        return from;
    }

    public ReviewStatus getTo() {
        return to;
    }
}
