package com.example.permit.schedule;

import java.time.LocalDate;
import java.util.List;

/**
 * 担当者の予定表（外部のサービス）を照会・更新する。
 * 本物の実装は HTTP などで外部を呼ぶ。このプロジェクトでは作らず、テストではモックや手書きの代役に差し替える。
 */
public interface ReviewerCalendarGateway {

    /**
     * その日に、その種類の審査を担当できる人の ID を返す。いなければ空のリスト。
     *
     * @throws CalendarTimeoutException 予定表の照会が時間内に終わらなかったとき
     */
    List<String> findAvailableReviewers(LocalDate date, ReviewKind kind);

    /** 予定表に予約を入れる。 */
    void reserve(Reservation reservation);
}
