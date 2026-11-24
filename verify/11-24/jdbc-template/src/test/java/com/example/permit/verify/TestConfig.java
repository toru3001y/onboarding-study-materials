package com.example.permit.verify;

import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 実測用の設定クラス（Boot なし）。すべてのテストクラスで同じ設定を使い、コンテキストを1つにする。 */
@Configuration
@EnableTransactionManagement
@ComponentScan("com.example.permit.review")
public class TestConfig {

    /**
     * study-postgres（docker run -p 127.0.0.1:55432:5432）の study データベース。
     * currentSchema で search_path をスキーマ verify_1124_jdbc にする（午前の verify_1124 とは別）。
     */
    static final String URL = "jdbc:postgresql://127.0.0.1:55432/study?currentSchema=verify_1124_jdbc";

    /** パスワードは環境変数から読む。未設定ならテストクラスごとスキップする（@EnabledIfEnvironmentVariable）。 */
    static final String PASSWORD_ENV = "STUDY_PG_PASSWORD";

    @Bean
    public DataSource dataSource() {
        return new DriverManagerDataSource(URL, "postgres", System.getenv(PASSWORD_ENV));
    }

    /** コンテキストの起動時に、スキーマとテーブルを作り直す（schema.sql）。 */
    @Bean
    public DataSourceInitializer dataSourceInitializer(DataSource dataSource) {
        DataSourceInitializer initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(new ResourceDatabasePopulator(new ClassPathResource("schema.sql")));
        return initializer;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public NamedParameterJdbcTemplate namedParameterJdbcTemplate(DataSource dataSource) {
        return new NamedParameterJdbcTemplate(dataSource);
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public RecordingNotifier reviewNotifier() {
        return new RecordingNotifier();
    }
}
