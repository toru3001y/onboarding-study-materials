package com.example.permit.verify;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 実測用の設定クラス。com.example.permit.notice の外に置き、スキャンに拾われないようにしている。 */
public final class TxConfigs {

    /** study-postgres（docker run -p 127.0.0.1:55432:5432）。パスワードは環境変数から読む。 */
    public static final String URL = "jdbc:postgresql://127.0.0.1:55432/study";
    public static final String PASSWORD_ENV = "STUDY_PG_PASSWORD";

    private static final Logger TX_LOGGER = Logger.getLogger("org.springframework.jdbc.datasource.DataSourceTransactionManager");

    private static boolean loggingEnabled;

    /** DataSourceTransactionManager の debug ログ（JUL の FINE）を標準エラーに出す。 */
    static synchronized void enableTxLogging() {
        if (loggingEnabled) {
            return;
        }
        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.FINE);
        TX_LOGGER.setLevel(Level.FINE);
        TX_LOGGER.addHandler(handler);
        loggingEnabled = true;
    }

    private TxConfigs() {
    }

    @Configuration
    public static class DbConfig {
        @Bean
        public DataSource dataSource() {
            return new DriverManagerDataSource(URL, "postgres", System.getenv(PASSWORD_ENV));
        }

        @Bean
        public JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        public PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    /** 既定（mode = PROXY、proxyTargetClass = false）。 */
    @Configuration
    @EnableTransactionManagement
    @ComponentScan("com.example.permit.notice")
    @Import(DbConfig.class)
    public static class JdkTxConfig {
    }

    @Configuration
    @EnableTransactionManagement(proxyTargetClass = true)
    @ComponentScan("com.example.permit.notice")
    @Import(DbConfig.class)
    public static class CglibTxConfig {
    }

    /** 子コンテキスト用：@EnableTransactionManagement なしで、同じパッケージをスキャンする（二重スキャン）。 */
    @Configuration
    @ComponentScan("com.example.permit.notice")
    public static class ChildScanConfig {
    }
}
