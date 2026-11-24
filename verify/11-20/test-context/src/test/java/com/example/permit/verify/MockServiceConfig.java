package com.example.permit.verify;

import org.mockito.Mockito;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.permit.schedule.service.ReviewScheduleService;

/**
 * テスト用の Root 設定：Service を Mockito のモックにして Bean にする。
 * Boot の @MockBean がないので、モックを返す @Bean メソッドを自分で書く。
 */
@Configuration
public class MockServiceConfig {

    @Bean
    public ReviewScheduleService reviewScheduleService() {
        ReviewScheduleService mock = Mockito.mock(ReviewScheduleService.class);
        System.out.println("[bean] モックの ReviewScheduleService を生成 " + System.identityHashCode(mock));
        return mock;
    }
}
