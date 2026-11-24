package com.example.permit.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Root Context：業務サービスをスキャンする。
 * StartupFailureConfig は、プロファイルを指定したときだけ起動エラーを起こす（実測用）。
 */
@Configuration
@ComponentScan("com.example.permit.service")
@Import(StartupFailureConfig.class)
public class RootConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Tokyo"));
    }
}
