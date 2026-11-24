package com.example.permit.verify;

import org.springframework.jdbc.core.JdbcTemplate;

/** テスト用：テーブルの状態を1行の文字列にして、比べやすくする。 */
final class Db {

    private Db() {
    }

    /** 例：「201=SCHEDULED, 202=DONE, 203=SCHEDULED / event=0 / log=0」 */
    static String snapshot(JdbcTemplate jdbc) {
        String schedules = String.join(", ", jdbc.queryForList(
                "SELECT id || '=' || status FROM review_schedule ORDER BY id", String.class));
        Integer events = jdbc.queryForObject("SELECT count(*) FROM review_schedule_event", Integer.class);
        Integer logs = jdbc.queryForObject("SELECT count(*) FROM review_operation_log", Integer.class);
        return (schedules.isEmpty() ? "(none)" : schedules) + " / event=" + events + " / log=" + logs;
    }

    /** テスト・コミットされた行を消す（自動コミット。テストのトランザクションの外で呼ぶ）。 */
    static void deleteAll(JdbcTemplate jdbc) {
        jdbc.update("DELETE FROM review_operation_log");
        jdbc.update("DELETE FROM review_schedule_event");
        jdbc.update("DELETE FROM review_schedule");
    }
}
