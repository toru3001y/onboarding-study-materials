package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** Servlet Context：Controller だけをスキャンする。 */
@Configuration
@EnableWebMvc
@ComponentScan("com.example.permit.web")
@Import(DoubleScanConfig.class)
public class WebConfig {
}
