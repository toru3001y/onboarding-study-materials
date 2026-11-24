package com.example.permit.notice;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class QualifiedNoticeService {

    private final NoticeSender sender;

    public QualifiedNoticeService(@Qualifier("postal") NoticeSender sender) {
        this.sender = sender;
    }

    public String channel() {
        return sender.channel();
    }
}
