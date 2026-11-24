package com.example.permit.verify;

import java.util.List;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 比較用：WebConfig に、日付を数値（配列）で書く設定を無効にする処理を足したもの。
 * Jackson の型を使う処理は IsoDateCustomizer に分けた（-P no-jackson でもテストの探索が失敗しないようにするため）。
 */
@Configuration
@EnableWebMvc
@ComponentScan("com.example.permit.schedule.web")
public class IsoDateWebConfig implements WebMvcConfigurer {

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        IsoDateCustomizer.disableTimestamps(converters);
    }
}
