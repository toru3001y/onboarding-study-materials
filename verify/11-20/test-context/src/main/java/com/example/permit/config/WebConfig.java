package com.example.permit.config;

import java.util.List;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.databind.SerializationFeature;

import com.example.permit.trace.TraceInterceptor;

/** Servlet 側のコンテキスト：Controller・アドバイスと、MVC の設定。 */
@Configuration
@EnableWebMvc
@ComponentScan("com.example.permit.schedule.web")
public class WebConfig implements WebMvcConfigurer {

    /** /review-schedules/** に、応答ヘッダー X-Trace を足す Interceptor を掛ける。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TraceInterceptor()).addPathPatterns("/review-schedules/**");
    }

    /** 11/17 と同じ：LocalDate を "2026-11-20" の文字列で書く。 */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter) {
                MappingJackson2HttpMessageConverter jackson = (MappingJackson2HttpMessageConverter) converter;
                jackson.getObjectMapper().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            }
        }
    }
}
