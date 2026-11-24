package com.example.permit.schedule.web;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.example.permit.trace.CallLog;

/**
 * Spring MVC の例外（入力エラーなど）と、想定外の例外を JSON にする。
 * ResponseEntityExceptionHandler を継承し、入力エラーの本文だけを作り直した。
 */
@RestControllerAdvice(basePackages = "com.example.permit.schedule.web")
@Order(2)
public class GlobalAdvice extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        CallLog.record("handler:GlobalAdvice.handleMethodArgumentNotValid");
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .sorted((a, b) -> a.getField().compareTo(b.getField()))
                .map(e -> Map.of("field", e.getField(), "code", String.valueOf(e.getCode())))
                .collect(Collectors.toList());
        return ResponseEntity.badRequest().body(Map.of("code", "INVALID_INPUT", "errors", errors));
    }

    /** 実測用：ResponseEntityExceptionHandler が処理したことを記録するだけで、本文は親クラスのまま（null）。 */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatus status, WebRequest request) {
        CallLog.record("handler:GlobalAdvice.handleExceptionInternal " + ex.getClass().getSimpleName() + " status=" + status.value());
        return super.handleExceptionInternal(ex, body, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpected(Exception ex) {
        CallLog.record("handler:GlobalAdvice.handleUnexpected " + ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("code", "UNEXPECTED"));
    }
}
