package com.example.permit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.service.ReviewScheduleService;

/**
 * Tomcat に配置する前に、各プロファイルで Root Context の起動がどう失敗するかを確かめる。
 * 例外の連鎖そのものは、Tomcat のログ（log/startup-*.log）で見る。
 */
class StartupFailureTest {

    @ParameterizedTest(name = "{0} → 外側 {1}、いちばん内側 {2}")
    @CsvSource({
            "missing-bean,   org.springframework.beans.factory.UnsatisfiedDependencyException, org.springframework.beans.factory.NoSuchBeanDefinitionException",
            "duplicate-bean, org.springframework.beans.factory.UnsatisfiedDependencyException, org.springframework.beans.factory.NoUniqueBeanDefinitionException",
            "ctor-throws,    org.springframework.beans.factory.BeanCreationException,          java.lang.IllegalStateException" })
    void プロファイルごとの起動エラー(String profile, Class<?> outer, Class<?> root) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().setActiveProfiles(profile);
        context.register(RootConfig.class);

        BeanCreationException e = assertThrows(BeanCreationException.class, context::refresh);

        assertEquals(outer, e.getClass());
        assertEquals(root, e.getMostSpecificCause().getClass());
    }

    @Test
    void プロファイルなしなら起動できる() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(RootConfig.class)) {
            assertEquals(1, context.getBeansOfType(ReviewScheduleService.class).size());
        }
    }

    @Test
    void 十日後が週末なら印を付ける() {
        Clock thursday = Clock.fixed(Instant.parse("2026-11-26T00:00:00Z"), ZoneId.of("Asia/Tokyo"));
        ReviewScheduleService service = new ReviewScheduleService(thursday);

        assertEquals("schedule 1: 2026-12-06 SUNDAY (weekend)", service.describe(1, 10));
        assertEquals("schedule 2: 2026-12-04 FRIDAY", service.describe(2, 8));
    }
}
