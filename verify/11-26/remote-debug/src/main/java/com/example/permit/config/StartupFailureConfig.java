package com.example.permit.config;

import java.time.Clock;
import java.time.ZoneOffset;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.example.permit.service.MailGateway;
import com.example.permit.service.ReviewLimitChecker;
import com.example.permit.service.ReviewNotifier;

/**
 * 実測用：プロファイルごとに、起動時の Bean のエラーを1つ起こす。
 * <ul>
 * <li>missing-bean：ReviewNotifier が MailGateway を要求するが、MailGateway の Bean がない</li>
 * <li>duplicate-bean：Clock の Bean が2つになり、ReviewScheduleService がどちらを受け取るか決まらない</li>
 * <li>ctor-throws：ReviewLimitChecker のコンストラクタが例外を投げる</li>
 * </ul>
 */
@Configuration
public class StartupFailureConfig {

    @Configuration
    @Profile("missing-bean")
    static class MissingBean {
        @Bean
        ReviewNotifier reviewNotifier(MailGateway mailGateway) {
            return new ReviewNotifier(mailGateway);
        }
    }

    @Configuration
    @Profile("duplicate-bean")
    static class DuplicateBean {
        @Bean
        Clock utcClock() {
            return Clock.system(ZoneOffset.UTC);
        }
    }

    @Configuration
    @Profile("ctor-throws")
    static class CtorThrows {
        @Bean
        ReviewLimitChecker reviewLimitChecker() {
            return new ReviewLimitChecker(null);
        }
    }
}
