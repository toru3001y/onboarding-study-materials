package com.example.permit.schedule;

/** 審査予定がない（404）。 */
public class ScheduleNotFoundException extends PermitBusinessException {

    private static final long serialVersionUID = 1L;

    public ScheduleNotFoundException(int id) {
        super("error.schedule.notFound", id);
    }
}
