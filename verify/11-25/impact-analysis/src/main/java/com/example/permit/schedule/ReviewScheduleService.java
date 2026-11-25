package com.example.permit.schedule;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 審査予定の状態を変える。状態ごとの決まりは ScheduleStatusRule に置く。 */
@Service
public class ReviewScheduleService {

    private static final Log log = LogFactory.getLog(ReviewScheduleService.class);

    private final ReviewScheduleRepository schedules;
    private final ScheduleStatusRule rule;

    public ReviewScheduleService(ReviewScheduleRepository schedules, ScheduleStatusRule rule) {
        this.schedules = schedules;
        this.rule = rule;
    }

    /** 予定 → 確定。 */
    @Transactional
    public void confirm(int id) {
        changeStatus(id, ScheduleStatus.CONFIRMED);
    }

    /** 確定 → 完了。 */
    @Transactional
    public void complete(int id) {
        changeStatus(id, ScheduleStatus.DONE);
    }

    private void changeStatus(int id, ScheduleStatus requested) {
        ReviewSchedule schedule = schedules.findById(id)
                .orElseThrow(() -> new ScheduleNotFoundException(id));
        ScheduleStatus current = schedule.status();
        if (!rule.nextStatuses(current).contains(requested)) {
            throw new ScheduleStateException(id, current, requested);
        }
        if (schedules.updateStatus(id, current, requested) != 1) {
            // 読んだあとに、ほかの操作で状態が変わった
            throw new ScheduleStateException(id, current, requested);
        }
        log.info("審査予定の状態を変えました: id=" + id + ", " + current + " -> " + requested);
    }
}
