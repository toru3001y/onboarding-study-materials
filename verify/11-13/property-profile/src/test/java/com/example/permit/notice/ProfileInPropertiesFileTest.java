package com.example.permit.notice;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;

/**
 * Boot の application.properties のつもりで、@PropertySource のファイルに spring.profiles.active を書いたらどうなるか。
 * 結果をそのまま記録する（期待値は決め打ちしない）。
 */
class ProfileInPropertiesFileTest {

    @Configuration
    @PropertySource("classpath:profile.properties") // spring.profiles.active=postal
    @Import(SenderProfileConfig.class)
    static class AppConfig {
    }

    @Test
    void PropertySourceのファイルに書いたspring_profiles_activeの効き方() {
        assumeTrue(System.getenv("SPRING_PROFILES_ACTIVE") == null, "環境変数が設定されているので省略");
        try (var ctx = new AnnotationConfigApplicationContext(AppConfig.class)) {
            System.out.println("[profile-in-file] property value=" + ctx.getEnvironment().getProperty("spring.profiles.active")
                    + ", active profiles=" + Arrays.toString(ctx.getEnvironment().getActiveProfiles())
                    + ", senders=" + Arrays.toString(ctx.getBeanNamesForType(NoticeSender.class)));
        }
    }
}
