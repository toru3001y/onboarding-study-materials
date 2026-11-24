package com.example.permit.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * 実測用：プロファイル double-scan のときだけ、Servlet Context でも service パッケージをスキャンする。
 * （WebConfig が {@code @ComponentScan("com.example.permit")} のように広く書かれていた状態の再現）
 */
@Configuration
@Profile("double-scan")
@ComponentScan("com.example.permit.service")
public class DoubleScanConfig {
}
