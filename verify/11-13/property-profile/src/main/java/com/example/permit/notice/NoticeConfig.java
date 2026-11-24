package com.example.permit.notice;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

/** 通知の設定値を notice.properties から読む。 */
@Configuration
@PropertySource(value = "classpath:notice.properties", encoding = "UTF-8")
public class NoticeConfig {

    @Bean
    public NoticeTemplate noticeTemplate(Environment env) {
        String senderName = env.getRequiredProperty("notice.sender-name-ja");
        int retry = env.getProperty("notice.retry", Integer.class, 1);
        return new NoticeTemplate(senderName, retry);
    }
}
