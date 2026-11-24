package com.example.permit.schedule.web;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.permit.schedule.ReviewerUnavailableException;

/** 入力エラーを 400、業務例外を 409 の JSON にする。 */
@RestControllerAdvice
public class ScheduleAdvice {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleInvalid(MethodArgumentNotValidException ex) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .sorted((a, b) -> a.getField().compareTo(b.getField()))
                .map(e -> Map.of("field", e.getField(), "code", String.valueOf(e.getCode())))
                .collect(Collectors.toList());
        return ResponseEntity.badRequest().body(Map.of("code", "INVALID_INPUT", "errors", errors));
    }

    @ExceptionHandler(ReviewerUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleUnavailable(ReviewerUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", "REVIEWER_UNAVAILABLE", "reviewer", ex.getReviewer()));
    }
}
