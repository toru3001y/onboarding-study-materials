package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.permit.notice.NoticeLogService;
import com.example.permit.notice.NoticeSendException;
import com.example.permit.notice.TxProbe;

class RollbackTest {

    private AnnotationConfigApplicationContext ctx;
    private JdbcTemplate jdbc;
    private NoticeLogService service;

    @BeforeEach
    void setUp() {
        Db.assumeConfigured();
        ctx = new AnnotationConfigApplicationContext(TxConfigs.JdkTxConfig.class);
        jdbc = ctx.getBean(JdbcTemplate.class);
        service = ctx.getBean(NoticeLogService.class);
        Db.reset(jdbc);
    }

    @AfterEach
    void tearDown() {
        if (ctx != null) {
            ctx.close();
        }
    }

    private void report(String label) {
        System.out.println(label + ": rows=" + Db.rows(jdbc) + ", probe=" + ctx.getBean(TxProbe.class).entries());
    }

    @Test
    void 非検査例外ならロールバックされる() {
        System.out.println("----- unchecked -----");
        assertThrows(IllegalStateException.class, () -> service.recordThenFailUnchecked("R-0001"));
        report("unchecked");
        assertEquals(List.of(), Db.rows(jdbc));
    }

    @Test
    void 検査例外ではロールバックされずコミットされる() {
        System.out.println("----- checked -----");
        assertThrows(NoticeSendException.class, () -> service.recordThenFailChecked("R-0002"));
        report("checked");
        assertEquals(List.of("R-0002"), Db.rows(jdbc));
    }

    @Test
    void rollbackForを指定すれば検査例外でもロールバックされる() {
        System.out.println("----- checked with rollbackFor -----");
        assertThrows(NoticeSendException.class, () -> service.recordThenFailCheckedWithRollbackFor("R-0003"));
        report("checked with rollbackFor");
        assertEquals(List.of(), Db.rows(jdbc));
    }

    @Test
    void プロキシ経由なら途中で失敗すると全件取り消される() {
        System.out.println("----- recordAllOrNothing via proxy -----");
        assertThrows(IllegalArgumentException.class, () -> service.recordAllOrNothing(List.of("R-0004", "BAD")));
        report("recordAllOrNothing via proxy");
        assertEquals(List.of(), Db.rows(jdbc));
    }

    @Test
    void 自己呼び出しではトランザクションが始まらず途中までの行が残る() {
        System.out.println("----- importAll (self-invocation) -----");
        assertThrows(IllegalArgumentException.class, () -> service.importAll(List.of("R-0005", "BAD")));
        report("importAll (self-invocation)");
        assertEquals(List.of("R-0005"), Db.rows(jdbc));
        assertEquals(List.of("importAll:tx=false", "recordAllOrNothing:tx=false"), ctx.getBean(TxProbe.class).entries());
    }
}
