package com.example.permit.notice;

import org.springframework.stereotype.Service;

@Service
public class NoticeService {

    private final NoticeSender sender;

    // コンストラクタが1つだけなので @Autowired を付けていない
    public NoticeService(NoticeSender sender) {
        this.sender = sender;
    }

    public String channel() {
        return sender.channel();
    }
}
