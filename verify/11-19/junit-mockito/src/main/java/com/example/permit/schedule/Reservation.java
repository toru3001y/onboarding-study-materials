package com.example.permit.schedule;

import java.time.LocalDate;

/** 担当者の予定表に入れる予約。record なので final クラスになる。 */
public record Reservation(String reviewerId, LocalDate date, ReviewKind kind) {
}
