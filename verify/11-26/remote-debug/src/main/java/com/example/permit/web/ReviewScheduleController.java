package com.example.permit.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.service.ReviewScheduleService;

/** GET /review-schedules/{id}?days=N → "schedule 1: 2026-12-10 THURSDAY" */
@RestController
public class ReviewScheduleController {

    private final ReviewScheduleService service;

    public ReviewScheduleController(ReviewScheduleService service) {
        this.service = service;
    }

    @GetMapping(path = "/review-schedules/{id}", produces = "text/plain")
    public String describe(@PathVariable long id, @RequestParam(defaultValue = "10") int days) {
        return service.describe(id, days);
    }
}
