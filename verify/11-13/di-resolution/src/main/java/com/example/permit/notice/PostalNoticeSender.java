package com.example.permit.notice;

public class PostalNoticeSender implements NoticeSender {

    @Override
    public String channel() {
        return "postal";
    }
}
