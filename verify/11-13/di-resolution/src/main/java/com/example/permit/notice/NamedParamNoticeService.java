package com.example.permit.notice;

import org.springframework.stereotype.Service;

@Service
public class NamedParamNoticeService {

    private final NoticeSender sender;

    // @Qualifier はない。引数名が Bean 名 "postalNoticeSender" と同じ
    public NamedParamNoticeService(NoticeSender postalNoticeSender) {
        this.sender = postalNoticeSender;
    }

    public String channel() {
        return sender.channel();
    }
}
