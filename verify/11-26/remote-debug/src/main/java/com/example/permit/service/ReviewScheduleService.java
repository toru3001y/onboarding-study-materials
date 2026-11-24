package com.example.permit.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;

import org.springframework.stereotype.Service;

/** 審査予定の説明を作る。jdb でブレークポイントを置いて、ローカル変数を見るための題材。 */
@Service
public class ReviewScheduleService {

    private final Clock clock;

    /** 引数名を Bean 名（clock）と変えてある。同じだと、Bean が2つあっても名前で1つに決まってしまう（11/13）。 */
    public ReviewScheduleService(Clock reviewClock) {
        this.clock = reviewClock;
    }

    public String describe(long id, int daysAhead) {
        LocalDate today = LocalDate.now(clock);
        LocalDate reviewDate = today.plusDays(daysAhead);
        DayOfWeek dayOfWeek = reviewDate.getDayOfWeek();
        boolean weekend = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
        String label = "schedule " + id + ": " + reviewDate + " " + dayOfWeek + (weekend ? " (weekend)" : "");
        return label;
    }
}
