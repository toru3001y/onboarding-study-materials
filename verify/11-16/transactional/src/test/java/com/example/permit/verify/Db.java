package com.example.permit.verify;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

/** テスト用：study_notice_log の準備と件数の確認。 */
public final class Db {

    private Db() {
    }

    /** パスワードの環境変数がなければテストをスキップする（値は出力しない）。 */
    public static void assumeConfigured() {
        String pw = System.getenv(TxConfigs.PASSWORD_ENV);
        assumeTrue(pw != null && !pw.isEmpty(), TxConfigs.PASSWORD_ENV + " が未設定のためスキップ");
        TxConfigs.enableTxLogging();
    }

    public static void reset(JdbcTemplate jdbc) {
        jdbc.execute("create table if not exists study_notice_log ("
                + "id serial primary key, receipt_no varchar(20) not null)");
        jdbc.execute("truncate table study_notice_log");
    }

    public static List<String> rows(JdbcTemplate jdbc) {
        return jdbc.queryForList("select receipt_no from study_notice_log order by id", String.class);
    }
}
