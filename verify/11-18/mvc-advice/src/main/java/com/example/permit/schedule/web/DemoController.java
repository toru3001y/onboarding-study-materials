package com.example.permit.schedule.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.schedule.ReviewerUnavailableException;
import com.example.permit.trace.CallLog;

/** 実測用：例外の種類ごとに、どのハンドラーが拾うかを確かめる。 */
@RestController
@RequestMapping("/demo")
public class DemoController {

    @GetMapping("/ok")
    public Map<String, String> ok() {
        CallLog.record("controller:ok");
        return Map.of("result", "ok");
    }

    @GetMapping("/unavailable")
    public Map<String, String> unavailable() {
        CallLog.record("controller:unavailable");
        throw new ReviewerUnavailableException("sato");
    }

    /** 業務例外を別の例外で包んで投げる。 */
    @GetMapping("/wrapped")
    public Map<String, String> wrapped() {
        CallLog.record("controller:wrapped");
        throw new IllegalStateException("wrapped", new ReviewerUnavailableException("sato"));
    }

    @GetMapping("/unexpected")
    public Map<String, String> unexpected() {
        CallLog.record("controller:unexpected");
        throw new IllegalArgumentException("unexpected");
    }

    /** FailingFilter が先に例外を投げるので、ここには来ない。 */
    @GetMapping("/filter-error")
    public Map<String, String> filterError() {
        CallLog.record("controller:filter-error");
        return Map.of("result", "unreachable");
    }

    /** 午後の資料用：ここに来るまでに通ったメソッドを、スタックトレースで出す。 */
    @GetMapping("/trace")
    public Map<String, String> trace() {
        CallLog.record("controller:trace");
        for (StackTraceElement e : new Throwable().getStackTrace()) {
            System.out.println("[stack:controller] " + e);
        }
        return Map.of("result", "traced");
    }
}
