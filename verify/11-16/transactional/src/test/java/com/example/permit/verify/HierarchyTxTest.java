package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.permit.notice.NoticeLogService;
import com.example.permit.notice.TxProbe;

/**
 * 11/13 午後の二重スキャンの続き。親（Root 相当）に @EnableTransactionManagement、
 * 子（Servlet 相当）は同じパッケージをスキャンするだけ。
 */
class HierarchyTxTest {

    /** 子コンテキストで、Controller の代わりに Service を受け取る Bean。 */
    static class ChildConsumer {
        final NoticeLogService service;

        ChildConsumer(NoticeLogService service) {
            this.service = service;
        }
    }

    private AnnotationConfigApplicationContext parent;
    private AnnotationConfigApplicationContext child;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        Db.assumeConfigured();
        parent = new AnnotationConfigApplicationContext(TxConfigs.JdkTxConfig.class);
        child = new AnnotationConfigApplicationContext();
        child.setParent(parent);
        child.register(TxConfigs.ChildScanConfig.class, ChildConsumer.class);
        child.refresh();
        jdbc = parent.getBean(JdbcTemplate.class);
        Db.reset(jdbc);
    }

    @AfterEach
    void tearDown() {
        if (child != null) {
            child.close();
        }
        if (parent != null) {
            parent.close();
        }
    }

    @Test
    void 子で二重にスキャンしたServiceにはトランザクションが掛からない() {
        NoticeLogService injected = child.getBean(ChildConsumer.class).service;
        NoticeLogService inParent = parent.getBean(NoticeLogService.class);
        System.out.println("child-injected: " + injected.getClass().getName() + ", aopProxy=" + AopUtils.isAopProxy(injected));
        System.out.println("parent bean: " + inParent.getClass().getName() + ", aopProxy=" + AopUtils.isAopProxy(inParent));
        assertFalse(AopUtils.isAopProxy(injected));
        assertTrue(AopUtils.isAopProxy(inParent));

        System.out.println("----- child-injected service -----");
        assertThrows(IllegalStateException.class, () -> injected.recordThenFailUnchecked("R-0021"));
        System.out.println("child-injected: rows=" + Db.rows(jdbc) + ", childProbe=" + child.getBean(TxProbe.class).entries());
        assertEquals(List.of("R-0021"), Db.rows(jdbc));

        System.out.println("----- parent service -----");
        assertThrows(IllegalStateException.class, () -> inParent.recordThenFailUnchecked("R-0022"));
        System.out.println("parent: rows=" + Db.rows(jdbc) + ", parentProbe=" + parent.getBean(TxProbe.class).entries());
        assertEquals(List.of("R-0021"), Db.rows(jdbc));
    }
}
