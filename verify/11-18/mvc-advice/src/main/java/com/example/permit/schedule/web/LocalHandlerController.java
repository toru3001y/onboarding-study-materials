package com.example.permit.schedule.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.trace.CallLog;

/** 比較用：Controller の中に、Exception を拾う @ExceptionHandler を持つ。 */
@RestController
@RequestMapping("/local")
public class LocalHandlerController {

    @GetMapping("/unavailable")
    public Map<String, String> unavailable() {
        CallLog.record("controller:local-unavailable");
        throw new ReviewerUnavailableException("suzuki");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleAny(Exception ex) {
        CallLog.record("handler:LocalHandlerController.handleAny " + ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("handledBy", "LocalHandlerController"));
    }
}
