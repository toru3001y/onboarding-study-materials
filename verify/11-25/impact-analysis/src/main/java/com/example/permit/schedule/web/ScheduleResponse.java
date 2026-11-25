package com.example.permit.schedule.web;

import com.example.permit.schedule.ScheduleStatus;

/** GET /schedules/{id} の応答。status は JSON では定数名の文字列になる。 */
public record ScheduleResponse(int id, String reviewer, ScheduleStatus status, String statusLabel) {
}
