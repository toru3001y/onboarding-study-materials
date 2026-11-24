package com.example.permit.schedule;

/** 予定表の照会が時間内に終わらなかった。ReviewerCalendarGateway の実装が投げる。 */
public class CalendarTimeoutException extends RuntimeException {

    public CalendarTimeoutException(String message) {
        super(message);
    }
}
