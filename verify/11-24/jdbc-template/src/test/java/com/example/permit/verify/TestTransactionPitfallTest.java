package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Commit;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.review.NotifyException;
import com.example.permit.review.OperationLogService;
import com.example.permit.review.ReviewScheduleService;

/**
 * 資料5節：テストの @Transactional の落とし穴。
 * TestTransaction.end() でテストのトランザクションを途中で終わらせ、そのあとコミット済みの状態を見る。
 * コミットされた行は、@AfterTransaction で消す（テストのトランザクションの外なので、自動コミット）。
 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
@Sql("data.sql")
class TestTransactionPitfallTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ReviewScheduleService service;

    @Autowired
    OperationLogService operationLog;

    @Autowired
    RecordingNotifier notifier;

    @AfterEach
    void resetNotifier() {
        notifier.reset();
    }

    @AfterTransaction
    void deleteCommittedRows() {
        Db.deleteAll(jdbc);
    }

    @Test
    @Commit
    void Commitを付けるとSqlのデータもテストの変更もコミットされる() {
        service.changeStatus(201, "CANCELLED", "reviewer unavailable");
        TestTransaction.end();
        String committed = Db.snapshot(jdbc);
        System.out.println("[5-3] committed = " + committed);
        assertEquals("201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1 / log=0", committed);
    }

    @Test
    void REQUIRES_NEWで書いた行はテストのロールバックのあとも残る() {
        operationLog.record(201, "CHANGE_STATUS CANCELLED");
        TestTransaction.end();
        String committed = Db.snapshot(jdbc);
        System.out.println("[5-4] committed = " + committed);
        assertEquals("(none) / event=0 / log=1", committed);
    }

    @Test
    void テストのトランザクションの中ではServiceのロールバックがまだ起きていない() {
        notifier.failNext();
        assertThrows(NotifyException.class,
                () -> service.changeStatusAndNotifyRollbackFor(201, "CANCELLED", "reviewer unavailable"));
        // Service は rollbackFor でロールバックするはずだが、テストのトランザクションに参加しているので、
        // ロールバックのみ（rollback-only）の印が付くだけ。テストの中では、変更がまだ見える
        String inTest = Db.snapshot(jdbc);
        System.out.println("[5-5] in test = " + inTest);
        assertEquals("201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1 / log=0", inTest);
        TestTransaction.end();
        String committed = Db.snapshot(jdbc);
        System.out.println("[5-5] committed = " + committed);
        assertEquals("(none) / event=0 / log=0", committed);
    }

    @Test
    void テストのトランザクションの中でSQLが失敗するとそのあとのSQLも失敗する() {
        assertThrows(DataAccessException.class,
                () -> service.changeStatus(201, "CANCELLED", ServiceRollbackTest.TOO_LONG_NOTE));
        DataAccessException next = assertThrows(DataAccessException.class, () -> Db.snapshot(jdbc));
        System.out.println("[5-6] " + next.getClass().getName() + ": " + next.getMessage());
        for (Throwable t = next.getCause(); t != null; t = t.getCause()) {
            String state = t instanceof java.sql.SQLException ? " (SQLState " + ((java.sql.SQLException) t).getSQLState() + ")" : "";
            System.out.println("[5-6]   cause " + t.getClass().getName() + state + ": " + t.getMessage());
        }
        // 2回目の SQL の直接の原因は 25P02（current transaction is aborted）。その先に、最初の失敗（22001）がつながっている
        assertEquals("25P02", ((java.sql.SQLException) next.getCause()).getSQLState());
    }
}
