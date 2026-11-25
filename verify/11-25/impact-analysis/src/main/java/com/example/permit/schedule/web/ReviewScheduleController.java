package com.example.permit.schedule.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleRepository;
import com.example.permit.schedule.ReviewScheduleService;
import com.example.permit.schedule.ScheduleLabels;
import com.example.permit.schedule.ScheduleNotFoundException;

@RestController
@RequestMapping("/schedules")
public class ReviewScheduleController {

    private final ReviewScheduleService service;
    private final ReviewScheduleRepository schedules;
    private final ScheduleLabels labels;

    public ReviewScheduleController(ReviewScheduleService service, ReviewScheduleRepository schedules,
            ScheduleLabels labels) {
        this.service = service;
        this.schedules = schedules;
        this.labels = labels;
    }

    @GetMapping("/{id}")
    public ScheduleResponse find(@PathVariable int id) {
        ReviewSchedule s = schedules.findById(id).orElseThrow(() -> new ScheduleNotFoundException(id));
        return new ScheduleResponse(s.id(), s.reviewer(), s.status(), labels.label(s.status()));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<Void> confirm(@PathVariable int id) {
        service.confirm(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<Void> complete(@PathVariable int id) {
        service.complete(id);
        return ResponseEntity.noContent().build();
    }
}
