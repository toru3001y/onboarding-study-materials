package com.example.permit.schedule;

/** 今の状態からは、その状態に移れない（409）。 */
public class ScheduleStateException extends PermitBusinessException {

    private static final long serialVersionUID = 1L;

    public ScheduleStateException(int id, ScheduleStatus current, ScheduleStatus requested) {
        super("error.schedule.state", id, current, requested);
    }
}
