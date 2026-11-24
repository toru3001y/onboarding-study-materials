package com.example.permit.review;

/** 通知の失敗。検査例外（Exception のサブクラスで、RuntimeException ではない）。 */
public class NotifyException extends Exception {

    private static final long serialVersionUID = 1L;

    public NotifyException(String message) {
        super(message);
    }
}
