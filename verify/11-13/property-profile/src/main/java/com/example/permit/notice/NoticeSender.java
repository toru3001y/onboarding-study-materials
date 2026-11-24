package com.example.permit.notice;

/** 審査結果の通知を送る部品。 */
public interface NoticeSender {

    /** 通知の経路（"mail" や "postal"）を返す。 */
    String channel();
}
