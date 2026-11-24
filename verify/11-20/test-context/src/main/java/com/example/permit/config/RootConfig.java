package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** Root コンテキスト：Service だけ。 */
@Configuration
@ComponentScan("com.example.permit.schedule.service")
public class RootConfig {
}
