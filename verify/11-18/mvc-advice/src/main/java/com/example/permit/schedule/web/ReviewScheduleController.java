package com.example.permit.schedule.web;

import java.net.URI;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleForm;
import com.example.permit.schedule.service.ReviewScheduleService;

@RestController
@RequestMapping("/review-schedules")
public class ReviewScheduleController {

    private final ReviewScheduleService service;

    public ReviewScheduleController(ReviewScheduleService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ReviewSchedule> register(@Valid @RequestBody ReviewScheduleForm form) {
        ReviewSchedule created = service.register(form);
        return ResponseEntity.created(URI.create("/review-schedules/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReviewSchedule> find(@PathVariable long id) {
        return service.find(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
