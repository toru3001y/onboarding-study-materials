package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.stereotype.Component;

class ValueTest {

    @Component
    static class Holder {
        @Value("${notice.sender-name}")
        String senderName;

        @Value("${notice.missing}")
        String missing;

        @Value("${notice.missing:none}")
        String missingWithDefault;
    }

    @Configuration
    @PropertySource("classpath:notice.properties")
    static class Lenient {
    }

    @Configuration
    @PropertySource("classpath:notice.properties")
    static class Strict {
        @Bean
        static PropertySourcesPlaceholderConfigurer placeholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }
    }

    @Test
    void PSPCがないとキーがなくても起動し_プレースホルダがそのまま入る() {
        try (var ctx = new AnnotationConfigApplicationContext(Lenient.class, Holder.class)) {
            Holder h = ctx.getBean(Holder.class);
            System.out.println("lenient: senderName=" + h.senderName + ", missing=" + h.missing
                    + ", missingWithDefault=" + h.missingWithDefault);
            assertEquals("Permit Office", h.senderName);
            assertEquals("${notice.missing}", h.missing);
            assertEquals("none", h.missingWithDefault);
        }
    }

    @Test
    void PSPCがあるとキーがないときに起動に失敗する() {
        var ex = assertThrows(BeanCreationException.class,
                () -> new AnnotationConfigApplicationContext(Strict.class, Holder.class));
        Chain.print("strict", ex);
    }
}
