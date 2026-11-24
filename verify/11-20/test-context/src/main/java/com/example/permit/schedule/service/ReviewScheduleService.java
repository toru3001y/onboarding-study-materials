package com.example.permit.schedule.service;

import java.util.Optional;

import com.example.permit.schedule.ReviewSchedule;
import com.example.permit.schedule.ReviewScheduleForm;
import com.example.permit.schedule.ReviewerUnavailableException;

/** 審査予定の登録と照会。テストではこのインターフェースをモックにする。 */
public interface ReviewScheduleService {

    /** @throws ReviewerUnavailableException 審査担当者が不在のとき */
    ReviewSchedule register(ReviewScheduleForm form);

    Optional<ReviewSchedule> find(long id);
}
