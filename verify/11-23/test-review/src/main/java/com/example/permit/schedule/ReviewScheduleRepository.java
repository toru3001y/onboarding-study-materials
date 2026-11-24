package com.example.permit.schedule;

import java.util.Optional;

/** 審査予定の保存先。本物は DB を使う。このプロジェクトでは作らず、テストではモックや手書きの代役に差し替える。 */
public interface ReviewScheduleRepository {

    Optional<ReviewSchedule> findById(long id);

    /** 保存したものを返す。id がなければ採番して付ける。 */
    ReviewSchedule save(ReviewSchedule schedule);
}
