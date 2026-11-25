package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ReviewScheduleServiceTest {

    private final InMemoryReviewScheduleRepository schedules = new InMemoryReviewScheduleRepository()
            .add(new ReviewSchedule(1, "審査員A", LocalDate.of(2026, 12, 1), ScheduleStatus.PLANNED))
            .add(new ReviewSchedule(2, "審査員B", LocalDate.of(2026, 12, 2), ScheduleStatus.DONE));
    private final ReviewScheduleService service = new ReviewScheduleService(schedules, new ScheduleStatusRule());

    @Test
    void 予定を確定にできる() {
        service.confirm(1);
        assertEquals(ScheduleStatus.CONFIRMED, schedules.findById(1).orElseThrow().status());
    }

    @Test
    void 予定から完了にはできない() {
        ScheduleStateException e = assertThrows(ScheduleStateException.class, () -> service.complete(1));
        assertEquals("error.schedule.state", e.getMessageCode());
        assertEquals(ScheduleStatus.PLANNED, schedules.findById(1).orElseThrow().status());
    }

    @Test
    void ない審査予定は404の例外() {
        ScheduleNotFoundException e = assertThrows(ScheduleNotFoundException.class, () -> service.confirm(99));
        assertEquals("error.schedule.notFound", e.getMessageCode());
    }
}
