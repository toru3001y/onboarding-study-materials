package com.example.permit.verify;

import java.util.Map;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.permit.trace.CallLog;

/** 比較用：Exception を拾うアドバイスを、ScheduleAdvice（@Order(1)）より先の順番にした。 */
@RestControllerAdvice
@Order(0)
public class EagerCatchAllAdvice {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleAny(Exception ex) {
        CallLog.record("handler:EagerCatchAllAdvice.handleAny " + ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("handledBy", "EagerCatchAllAdvice"));
    }
}
