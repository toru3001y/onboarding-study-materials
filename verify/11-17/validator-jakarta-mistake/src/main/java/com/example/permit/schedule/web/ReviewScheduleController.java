package com.example.permit.schedule.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import javax.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    /** 登録。201 と Location ヘッダーを返す。 */
    @PostMapping
    public ResponseEntity<ReviewSchedule> register(@Valid @RequestBody ReviewScheduleForm form) {
        ReviewSchedule created = service.register(form);
        return ResponseEntity.created(URI.create("/review-schedules/" + created.id())).body(created);
    }

    /** 比較用：@Valid を付け忘れた登録。 */
    @PostMapping("/without-valid")
    public ResponseEntity<ReviewSchedule> registerWithoutValid(@RequestBody ReviewScheduleForm form) {
        ReviewSchedule created = service.register(form);
        return ResponseEntity.created(URI.create("/review-schedules/" + created.id())).body(created);
    }

    /** 詳細。見つからなければ 404。 */
    @GetMapping("/{id}")
    public ResponseEntity<ReviewSchedule> find(@PathVariable long id) {
        return service.find(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    /** 審査日で検索。reviewer は任意、limit は既定値 20。 */
    @GetMapping
    public List<ReviewSchedule> search(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String reviewer,
            @RequestParam(defaultValue = "20") int limit) {
        return service.search(date, reviewer, limit);
    }

    /** 比較用：@DateTimeFormat を付けていない LocalDate の受け取り。 */
    @GetMapping("/plain-date")
    public List<ReviewSchedule> searchPlainDate(@RequestParam LocalDate date) {
        return service.search(date, null, 20);
    }
}
