package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.AFTER_TEST_METHOD;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import com.example.permit.review.NotifyException;
import com.example.permit.review.ReviewScheduleService;

/**
 * 資料3節：@Transactional で2つのテーブルの更新をまとめる。
 * Service のトランザクションが本当にコミット・ロールバックしたかを見るため、テストには @Transactional を付けない。
 * そのため @Sql のデータはコミットされる。前後に cleanup.sql を流して消す。
 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Sql({ "cleanup.sql", "data.sql" })
@Sql(scripts = "cleanup.sql", executionPhase = AFTER_TEST_METHOD)
class ServiceRollbackTest {

    static final String BEFORE = "201=SCHEDULED, 202=DONE, 203=SCHEDULED / event=0 / log=0";

    /** 21文字。review_schedule_event.note は varchar(20) なので、履歴の INSERT が失敗する */
    static final String TOO_LONG_NOTE = "x".repeat(21);

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ReviewScheduleService service;

    @Autowired
    RecordingNotifier notifier;

    @AfterEach
    void resetNotifier() {
        notifier.reset();
    }

    @Test
    void 正常に終われば両方のテーブルがコミットされる() {
        assertEquals(BEFORE, Db.snapshot(jdbc));
        service.changeStatus(201, "CANCELLED", "reviewer unavailable");
        String after = Db.snapshot(jdbc);
        System.out.println("[3-1] after = " + after);
        assertEquals("201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1 / log=0", after);
    }

    @Test
    void 履歴のINSERTが失敗すると状態のUPDATEも戻る() {
        DataAccessException e = assertThrows(DataAccessException.class,
                () -> service.changeStatus(201, "CANCELLED", TOO_LONG_NOTE));
        String after = Db.snapshot(jdbc);
        System.out.println("[3-2] " + e.getClass().getName() + ": " + e.getMostSpecificCause().getMessage());
        System.out.println("[3-2] after = " + after);
        assertEquals(BEFORE, after);
    }

    @Test
    void 検査例外では既定でロールバックされず両方ともコミットされる() {
        notifier.failNext();
        NotifyException e = assertThrows(NotifyException.class,
                () -> service.changeStatusAndNotify(201, "CANCELLED", "reviewer unavailable"));
        String after = Db.snapshot(jdbc);
        System.out.println("[3-3] " + e.getClass().getName() + ": " + e.getMessage());
        System.out.println("[3-3] after = " + after);
        assertEquals("201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1 / log=0", after);
    }

    @Test
    void rollbackForを指定すれば検査例外でも両方とも戻る() {
        notifier.failNext();
        NotifyException e = assertThrows(NotifyException.class,
                () -> service.changeStatusAndNotifyRollbackFor(201, "CANCELLED", "reviewer unavailable"));
        String after = Db.snapshot(jdbc);
        System.out.println("[3-4] " + e.getClass().getName() + ": " + e.getMessage());
        System.out.println("[3-4] after = " + after);
        assertEquals(BEFORE, after);
    }
}
