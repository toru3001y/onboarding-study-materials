package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** Root Context：業務サービスだけをスキャンする。 */
@Configuration
@ComponentScan("com.example.permit.service")
public class RootConfig {
}
