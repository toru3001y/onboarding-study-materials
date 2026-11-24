package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

class ProfileTest {

    @Configuration
    static class DefaultSender {
        @Bean
        @Profile("default")
        NoticeSender fallbackNoticeSender() {
            return () -> "fallback";
        }
    }

    @AfterEach
    void clearSystemProperty() {
        System.clearProperty("spring.profiles.active");
    }

    @Test
    void プロファイルを何も指定しないとBeanがなく起動に失敗する() {
        assumeTrue(System.getenv("SPRING_PROFILES_ACTIVE") == null, "環境変数が設定されているので省略");
        var ex = assertThrows(UnsatisfiedDependencyException.class,
                () -> new AnnotationConfigApplicationContext(SenderProfileConfig.class, NoticeService.class));
        Chain.print("no-profile", ex);
        assertInstanceOf(NoSuchBeanDefinitionException.class, ex.getCause());
    }

    @Test
    void setActiveProfilesで指定する() {
        try (var ctx = new AnnotationConfigApplicationContext()) {
            ctx.getEnvironment().setActiveProfiles("postal");
            ctx.register(SenderProfileConfig.class, NoticeService.class);
            ctx.refresh();
            assertEquals("postal", ctx.getBean(NoticeService.class).channel());
        }
    }

    @Test
    void システムプロパティspring_profiles_activeで指定する() {
        System.setProperty("spring.profiles.active", "mail");
        try (var ctx = new AnnotationConfigApplicationContext(SenderProfileConfig.class, NoticeService.class)) {
            assertEquals("mail", ctx.getBean(NoticeService.class).channel());
        }
    }

    @Test
    void ServletContextのパラメータで指定する() {
        MockServletContext servletContext = new MockServletContext();
        servletContext.addInitParameter("spring.profiles.active", "postal");

        try (var ctx = new AnnotationConfigWebApplicationContext()) {
            ctx.setServletContext(servletContext);
            ctx.register(SenderProfileConfig.class, NoticeService.class);
            ctx.refresh();
            assertEquals("postal", ctx.getBean(NoticeService.class).channel());
            System.out.println("web property sources (search order): " + ctx.getEnvironment().getPropertySources());
        }
    }

    @Test
    void 環境変数SPRING_PROFILES_ACTIVEで指定する() {
        String env = System.getenv("SPRING_PROFILES_ACTIVE");
        assumeTrue(env != null, "環境変数 SPRING_PROFILES_ACTIVE を設定して実行したときだけ確かめる");
        try (var ctx = new AnnotationConfigApplicationContext(SenderProfileConfig.class, NoticeService.class)) {
            System.out.println("SPRING_PROFILES_ACTIVE=" + env + " -> active profiles "
                    + Arrays.toString(ctx.getEnvironment().getActiveProfiles()) + ", channel="
                    + ctx.getBean(NoticeService.class).channel());
            assertEquals(env, ctx.getBean(NoticeService.class).channel());
        }
    }

    @Test
    void 何も有効でなければdefaultプロファイルが有効になる() {
        assumeTrue(System.getenv("SPRING_PROFILES_ACTIVE") == null, "環境変数が設定されているので省略");
        try (var ctx = new AnnotationConfigApplicationContext(DefaultSender.class)) {
            System.out.println("active=" + Arrays.toString(ctx.getEnvironment().getActiveProfiles())
                    + ", default=" + Arrays.toString(ctx.getEnvironment().getDefaultProfiles()));
            assertTrue(ctx.containsBean("fallbackNoticeSender"));
        }
    }

    @Test
    void どれかのプロファイルを有効にするとdefaultは無効になる() {
        try (var ctx = new AnnotationConfigApplicationContext()) {
            ctx.getEnvironment().setActiveProfiles("mail");
            ctx.register(DefaultSender.class);
            ctx.refresh();
            assertFalse(ctx.containsBean("fallbackNoticeSender"));
        }
    }
}
