package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** Jackson・Bean Validation の設定は何も書いていない（@EnableWebMvc の既定のまま）。 */
@Configuration
@EnableWebMvc
@ComponentScan("com.example.permit.schedule.web")
public class WebConfig {
}
