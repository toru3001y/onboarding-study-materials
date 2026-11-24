package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.AFTER_TEST_METHOD;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.UnexpectedRollbackException;

import com.example.permit.review.ReviewScheduleService;

/** 資料4節：伝播。ServiceRollbackTest と同じく、テストには @Transactional を付けない。 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Sql({ "cleanup.sql", "data.sql" })
@Sql(scripts = "cleanup.sql", executionPhase = AFTER_TEST_METHOD)
class PropagationTest {

    static final String BEFORE = ServiceRollbackTest.BEFORE;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ReviewScheduleService service;

    @Test
    void REQUIREDの内側の例外をcatchしても外側のコミットでUnexpectedRollbackExceptionになる() {
        // 202 は DONE。StatusRule.verifyChangeable が IllegalStateException を投げ、Service はそれを catch して続ける
        UnexpectedRollbackException e = assertThrows(UnexpectedRollbackException.class,
                () -> service.changeStatusIgnoringRuleViolation(202, "CANCELLED"));
        String after = Db.snapshot(jdbc);
        System.out.println("[4-1] " + e.getClass().getName() + ": " + e.getMessage());
        System.out.println("[4-1] after = " + after);
        assertEquals(BEFORE, after);
    }

    @Test
    void REQUIRES_NEWの内側の例外をcatchすれば外側はコミットされる() {
        service.changeStatusIgnoringRuleViolationInNewTransaction(202, "CANCELLED");
        String after = Db.snapshot(jdbc);
        System.out.println("[4-3] no exception, after = " + after);
        assertEquals("201=SCHEDULED, 202=CANCELLED, 203=SCHEDULED / event=1 / log=0", after);
    }

    @Test
    void REQUIRES_NEWの記録は外側がロールバックしても残る() {
        DataAccessException e = assertThrows(DataAccessException.class,
                () -> service.changeStatusWithOperationLog(201, "CANCELLED", ServiceRollbackTest.TOO_LONG_NOTE));
        String after = Db.snapshot(jdbc);
        System.out.println("[4-2] " + e.getClass().getName());
        System.out.println("[4-2] after = " + after);
        assertEquals("201=SCHEDULED, 202=DONE, 203=SCHEDULED / event=0 / log=1", after);
    }
}
