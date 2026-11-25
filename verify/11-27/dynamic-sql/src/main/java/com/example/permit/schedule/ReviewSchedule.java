package com.example.permit.schedule;

import java.time.LocalDate;

/** 審査予定（review_schedule の1行）。 */
public record ReviewSchedule(int id, String reviewer, LocalDate reviewDate, String status) {
}
