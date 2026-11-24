package com.example.permit.schedule.web;

import java.util.Map;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.trace.CallLog;

/** 業務例外を 409 にする。GlobalAdvice より先に調べられるよう、順番を小さくした。 */
@RestControllerAdvice(basePackages = "com.example.permit.schedule.web")
@Order(1)
public class ScheduleAdvice {

    @ExceptionHandler(ReviewerUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleUnavailable(ReviewerUnavailableException ex) {
        CallLog.record("handler:ScheduleAdvice.handleUnavailable");
        // 午後の資料用：例外ハンドラーまでに通ったメソッドを、スタックトレースで出す
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            System.out.println("[stack:handler] " + e);
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", "REVIEWER_UNAVAILABLE", "reviewer", ex.getReviewer()));
    }
}
