package com.example.permit.schedule.web;

import java.util.Locale;
import java.util.Map;

import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.permit.schedule.PermitBusinessException;
import com.example.permit.schedule.ScheduleNotFoundException;

/** 業務エラーを {"code": …, "message": …} の形で返す。見つからないときは 404、それ以外の業務エラーは 409。 */
@RestControllerAdvice
public class BusinessExceptionHandler {

    private final MessageSource messages;

    public BusinessExceptionHandler(MessageSource messages) {
        this.messages = messages;
    }

    @ExceptionHandler(ScheduleNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ScheduleNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(PermitBusinessException.class)
    public ResponseEntity<Map<String, String>> business(PermitBusinessException e) {
        return body(HttpStatus.CONFLICT, e);
    }

    private ResponseEntity<Map<String, String>> body(HttpStatus status, PermitBusinessException e) {
        String message = messages.getMessage(e.getMessageCode(), e.getArgs(), Locale.JAPAN);
        return ResponseEntity.status(status).body(Map.of("code", e.getMessageCode(), "message", message));
    }
}
