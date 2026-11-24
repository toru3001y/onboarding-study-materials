package com.example.permit.plain.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.trace.CallLog;

/** 比較用：@ControllerAdvice の basePackages の外に置いた Controller。 */
@RestController
@RequestMapping("/plain")
public class PlainController {

    @ResponseStatus(code = HttpStatus.LOCKED, reason = "schedule is locked")
    public static class ScheduleLockedException extends RuntimeException {
        public ScheduleLockedException() {
            super("locked");
        }
    }

    @GetMapping("/locked")
    public Map<String, String> locked() {
        CallLog.record("controller:plain-locked");
        throw new ScheduleLockedException();
    }

    @GetMapping("/unexpected")
    public Map<String, String> unexpected() {
        CallLog.record("controller:plain-unexpected");
        throw new IllegalArgumentException("unexpected in plain");
    }
}
