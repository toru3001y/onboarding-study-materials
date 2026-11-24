package com.example.permit.schedule;

/** 審査予定の業務例外の親クラス。 */
public class ReviewScheduleException extends RuntimeException {

    public ReviewScheduleException(String message) {
        super(message);
    }

    public ReviewScheduleException(String message, Throwable cause) {
        super(message, cause);
    }
}
