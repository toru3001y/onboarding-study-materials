package com.example.permit.schedule.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.permit.schedule.InvalidReviewDateException;
import com.example.permit.schedule.ReservationFailedException;
import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.schedule.ScheduleLookupFailedException;

/**
 * 業務例外をステータスコードに変える。
 * <ul>
 * <li>審査日が範囲外 → 400</li>
 * <li>担当できる人がいない → 409</li>
 * <li>予定表の照会・予約に失敗した → 503</li>
 * </ul>
 */
@RestControllerAdvice
public class ScheduleAdvice {

    @ExceptionHandler(InvalidReviewDateException.class)
    public ResponseEntity<Map<String, String>> invalidDate(InvalidReviewDateException e) {
        return error(HttpStatus.BAD_REQUEST, e.getReason().name(), e.getMessage());
    }

    @ExceptionHandler(ReviewerUnavailableException.class)
    public ResponseEntity<Map<String, String>> unavailable(ReviewerUnavailableException e) {
        return error(HttpStatus.CONFLICT, "REVIEWER_UNAVAILABLE", e.getMessage());
    }

    @ExceptionHandler({ ScheduleLookupFailedException.class, ReservationFailedException.class })
    public ResponseEntity<Map<String, String>> calendarFailed(RuntimeException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "CALENDAR_FAILED", e.getMessage());
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(Map.of("code", code, "message", message));
    }
}
