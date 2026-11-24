package com.example.permit.notice;

/** 通知の送信に失敗したことを表す検査例外。 */
public class NoticeSendException extends Exception {

    private static final long serialVersionUID = 1L;

    public NoticeSendException(String message) {
        super(message);
    }
}
