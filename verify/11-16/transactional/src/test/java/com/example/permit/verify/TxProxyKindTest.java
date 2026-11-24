package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.example.permit.notice.NoticeArchive;
import com.example.permit.notice.NoticeLogService;

class TxProxyKindTest {

    @BeforeEach
    void db() {
        Db.assumeConfigured();
    }

    @Test
    void 既定ではインターフェースがあればJDKプロキシ_なければCGLIB() {
        try (var ctx = new AnnotationConfigApplicationContext(TxConfigs.JdkTxConfig.class)) {
            Object log = ctx.getBean(NoticeLogService.class);
            Object archive = ctx.getBean(NoticeArchive.class);
            System.out.println("[proxyTargetClass=false] noticeLogService: " + log.getClass().getName());
            System.out.println("[proxyTargetClass=false] noticeArchive: " + archive.getClass().getName());
            assertTrue(AopUtils.isJdkDynamicProxy(log));
            assertTrue(AopUtils.isCglibProxy(archive));
        }
    }

    @Test
    void proxyTargetClassをtrueにするとどちらもCGLIB() {
        try (var ctx = new AnnotationConfigApplicationContext(TxConfigs.CglibTxConfig.class)) {
            Object log = ctx.getBean(NoticeLogService.class);
            System.out.println("[proxyTargetClass=true] noticeLogService: " + log.getClass().getName());
            assertTrue(AopUtils.isCglibProxy(log));
        }
    }
}
