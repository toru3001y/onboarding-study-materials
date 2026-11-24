package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.permit.verify.Db;
import com.example.permit.verify.TxConfigs;

/** package-private のメソッドを呼ぶため、NoticeArchive と同じパッケージに置いている。 */
class NonPublicMethodTest {

    private AnnotationConfigApplicationContext ctx;
    private JdbcTemplate jdbc;
    private NoticeArchive archive;

    @BeforeEach
    void setUp() {
        Db.assumeConfigured();
        ctx = new AnnotationConfigApplicationContext(TxConfigs.JdkTxConfig.class);
        jdbc = ctx.getBean(JdbcTemplate.class);
        archive = ctx.getBean(NoticeArchive.class);
        Db.reset(jdbc);
    }

    @AfterEach
    void tearDown() {
        if (ctx != null) {
            ctx.close();
        }
    }

    @Test
    void publicのメソッドならロールバックされる() {
        System.out.println("----- archive public -----");
        assertThrows(IllegalStateException.class, () -> archive.archiveThenFail("R-0011"));
        System.out.println("archive public: class=" + archive.getClass().getName() + ", rows=" + Db.rows(jdbc)
                + ", probe=" + ctx.getBean(TxProbe.class).entries());
        assertEquals(List.of(), Db.rows(jdbc));
    }

    @Test
    void publicでないメソッドのTransactionalはエラーも出ずに無視される() {
        System.out.println("----- archive package-private -----");
        assertThrows(IllegalStateException.class, () -> archive.archiveThenFailPackagePrivate("R-0012"));
        System.out.println("archive package-private: rows=" + Db.rows(jdbc)
                + ", probe=" + ctx.getBean(TxProbe.class).entries());
        assertEquals(List.of("R-0012"), Db.rows(jdbc));
        assertEquals(List.of("archiveThenFailPackagePrivate:tx=false"), ctx.getBean(TxProbe.class).entries());
    }
}
