package com.example.permit.notice;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** 有効なプロファイルによって、登録する NoticeSender を切り替える。 */
@Configuration
public class SenderProfileConfig {

    @Bean
    @Profile("mail")
    public NoticeSender mailNoticeSender() {
        return new MailNoticeSender();
    }

    @Bean
    @Profile("postal")
    public NoticeSender postalNoticeSender() {
        return new PostalNoticeSender();
    }
}
