package com.example.permit.notice;

public class MailNoticeSender implements NoticeSender {

    @Override
    public String channel() {
        return "mail";
    }
}
