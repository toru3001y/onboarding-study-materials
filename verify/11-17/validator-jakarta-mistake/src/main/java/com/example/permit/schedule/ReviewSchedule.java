package com.example.permit.schedule;

import java.time.LocalDate;

/** 審査予定。レスポンスに使う。 */
public record ReviewSchedule(long id, String receiptNo, LocalDate reviewDate, String reviewer) {
}
