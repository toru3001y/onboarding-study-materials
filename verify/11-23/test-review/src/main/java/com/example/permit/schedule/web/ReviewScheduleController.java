package com.example.permit.schedule.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewSchedulePlanner;

/** 審査予定の登録。例外は ScheduleAdvice がステータスコードに変える。 */
@RestController
@RequestMapping("/review-schedules")
public class ReviewScheduleController {

    private final ReviewSchedulePlanner planner;

    public ReviewScheduleController(ReviewSchedulePlanner planner) {
        this.planner = planner;
    }

    @PostMapping
    public ResponseEntity<ReviewScheduleResponse> create(@RequestBody ReviewScheduleRequest request) {
        ReviewSchedule saved = planner.plan(request.getReviewDate(), request.getKind());
        return ResponseEntity.status(HttpStatus.CREATED).body(ReviewScheduleResponse.of(saved));
    }
}
