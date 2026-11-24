package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanDefinitionStoreException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

class PropertySourceTest {

    @Configuration
    @PropertySource("classpath:notice.properties") // encoding を指定しない
    static class NoEncoding {
    }

    @Configuration
    @PropertySource("classpath:nothing.properties")
    static class MissingFile {
    }

    @Configuration
    @PropertySource(value = "classpath:nothing.properties", ignoreResourceNotFound = true)
    static class MissingFileIgnored {
    }

    @AfterEach
    void clearSystemProperty() {
        System.clearProperty("notice.sender-name");
    }

    @Test
    void Environmentから値を読む() {
        try (var ctx = new AnnotationConfigApplicationContext(NoEncoding.class)) {
            Environment env = ctx.getEnvironment();
            assertEquals("Permit Office", env.getProperty("notice.sender-name"));
            assertEquals(3, env.getProperty("notice.retry", Integer.class));
            assertNull(env.getProperty("notice.missing"));
            assertEquals("none", env.getProperty("notice.missing", "none"));

            var ex = assertThrows(IllegalStateException.class, () -> env.getRequiredProperty("notice.missing"));
            System.out.println("getRequiredProperty: " + ex);
        }
    }

    @Test
    void encodingを指定しないと日本語が化ける() {
        try (var ctx = new AnnotationConfigApplicationContext(NoEncoding.class)) {
            String value = ctx.getEnvironment().getProperty("notice.sender-name-ja");
            System.out.println("no encoding : length=" + value.length() + " " + Escape.of(value));
            assertNotEquals("申請管理係", value);
        }
    }

    @Test
    void encodingにUTF8を指定すると正しく読める() {
        try (var ctx = new AnnotationConfigApplicationContext(NoticeConfig.class)) {
            NoticeTemplate template = ctx.getBean(NoticeTemplate.class);
            System.out.println("UTF-8       : length=" + template.senderName().length() + " "
                    + Escape.of(template.senderName()));
            assertEquals("申請管理係", template.senderName());
            assertEquals(3, template.retry());
        }
    }

    @Test
    void ファイルがないと起動に失敗する() {
        var ex = assertThrows(BeanDefinitionStoreException.class,
                () -> new AnnotationConfigApplicationContext(MissingFile.class));
        Chain.print("missing-file", ex);
    }

    @Test
    void ignoreResourceNotFoundならファイルがなくても起動する() {
        try (var ctx = new AnnotationConfigApplicationContext(MissingFileIgnored.class)) {
            assertNull(ctx.getEnvironment().getProperty("notice.sender-name"));
        }
    }

    @Test
    void システムプロパティはPropertySourceのファイルより優先される() {
        System.setProperty("notice.sender-name", "From System Property");
        try (var ctx = new AnnotationConfigApplicationContext(NoEncoding.class)) {
            assertEquals("From System Property", ctx.getEnvironment().getProperty("notice.sender-name"));
            System.out.println("property sources (search order): " + ctx.getEnvironment().getPropertySources());
        }
    }
}
