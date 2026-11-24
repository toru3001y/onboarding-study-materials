package com.example.permit.verify;

import org.springframework.util.ClassUtils;

/** @EnabledIf 用：テストのクラスパスに何があるか（-P no-jsr310 / -P no-jackson で変わる）。 */
public final class Classpath {

    private Classpath() {
    }

    private static boolean present(String className) {
        return ClassUtils.isPresent(className, Classpath.class.getClassLoader());
    }

    public static boolean jackson() {
        return present("com.fasterxml.jackson.databind.ObjectMapper");
    }

    public static boolean jsr310() {
        return present("com.fasterxml.jackson.datatype.jsr310.JavaTimeModule");
    }

    public static boolean jacksonWithJsr310() {
        return jackson() && jsr310();
    }

    public static boolean jacksonWithoutJsr310() {
        return jackson() && !jsr310();
    }

    public static boolean noJackson() {
        return !jackson();
    }
}
