package com.example.permit.schedule;

import org.springframework.context.support.ResourceBundleMessageSource;

/** テスト用の MessageSource（src/main/resources/messages.properties を UTF-8 で読む）。 */
public final class Messages {

    private Messages() {
    }

    public static ResourceBundleMessageSource create() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }
}
