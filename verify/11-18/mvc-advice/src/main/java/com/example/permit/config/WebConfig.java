package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.example.permit.trace.TraceInterceptor;

@Configuration
@EnableWebMvc
@ComponentScan({ "com.example.permit.schedule.web", "com.example.permit.plain.web" })
public class WebConfig implements WebMvcConfigurer {

    /** 登録した順に preHandle が呼ばれる。B は /demo/** と /review-schedules/** だけ。 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new TraceInterceptor("A"));
        registry.addInterceptor(new TraceInterceptor("B")).addPathPatterns("/demo/**", "/review-schedules/**");
    }

    /** 画面（別オリジン）からの呼び出しを、/review-schedules/** だけ許可する。 */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/review-schedules/**")
                .allowedOrigins("http://localhost:8081")
                .allowedMethods("GET", "POST");
    }
}
