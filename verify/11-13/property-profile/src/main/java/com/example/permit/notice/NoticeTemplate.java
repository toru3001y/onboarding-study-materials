package com.example.permit.notice;

/** 通知文の差出人名と、送信に失敗したときの再試行回数。 */
public record NoticeTemplate(String senderName, int retry) {
}
