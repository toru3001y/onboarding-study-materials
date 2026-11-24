package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.context.transaction.BeforeTransaction;
import org.springframework.transaction.annotation.Transactional;

import com.example.permit.review.ReviewScheduleService;

/**
 * 資料5節：テストの @Transactional。@Sql のデータもテストの変更も、テストごとにロールバックされる。
 * @BeforeTransaction・@AfterTransaction は、テストのトランザクションの外で動くので、コミット済みの状態が見える。
 */
@SpringJUnitConfig(TestConfig.class)
@EnabledIfEnvironmentVariable(named = TestConfig.PASSWORD_ENV, matches = ".+")
@Transactional
@Sql("data.sql")
class TestRollbackTest {

    static final String EMPTY = "(none) / event=0 / log=0";

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ReviewScheduleService service;

    @BeforeTransaction
    void beforeTransaction() {
        String committed = Db.snapshot(jdbc);
        System.out.println("[5-0] before transaction = " + committed);
        assertEquals(EMPTY, committed);
    }

    @AfterTransaction
    void afterTransaction() {
        String committed = Db.snapshot(jdbc);
        System.out.println("[5-0] after transaction = " + committed);
        assertEquals(EMPTY, committed);
    }

    @Test
    void テストの中ではSqlで入れたデータとServiceの変更が見える_1() {
        service.changeStatus(201, "CANCELLED", "reviewer unavailable");
        String inTest = Db.snapshot(jdbc);
        System.out.println("[5-1] in test = " + inTest);
        assertEquals("201=CANCELLED, 202=DONE, 203=SCHEDULED / event=1 / log=0", inTest);
    }

    @Test
    void テストの中ではSqlで入れたデータとServiceの変更が見える_2() {
        service.changeStatus(203, "DONE", null);
        String inTest = Db.snapshot(jdbc);
        System.out.println("[5-2] in test = " + inTest);
        assertEquals("201=SCHEDULED, 202=DONE, 203=DONE / event=1 / log=0", inTest);
    }
}
