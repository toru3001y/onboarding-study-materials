package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.example.permit.review.AdviceLog;
import com.example.permit.review.NoticeWriter;
import com.example.permit.review.ReviewService;
import com.example.permit.review.ReviewServiceImpl;
import com.example.permit.review.RoleHolder;

class ProxyKindTest {

    private static String describe(Object bean) {
        Class<?> c = bean.getClass();
        return c.getName() + " (super=" + c.getSuperclass().getName()
                + ", interfaces=" + Arrays.toString(c.getInterfaces())
                + ", jdk=" + AopUtils.isJdkDynamicProxy(bean) + ", cglib=" + AopUtils.isCglibProxy(bean) + ")";
    }

    @Test
    void 既定ではインターフェースがあればJDKプロキシ_なければCGLIB() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.JdkConfig.class)) {
            Object review = ctx.getBean(ReviewService.class);
            Object writer = ctx.getBean(NoticeWriter.class);
            System.out.println("[proxyTargetClass=false] reviewService: " + describe(review));
            System.out.println("[proxyTargetClass=false] noticeWriter: " + describe(writer));
            assertTrue(AopUtils.isJdkDynamicProxy(review));
            assertTrue(AopUtils.isCglibProxy(writer));
        }
    }

    @Test
    void proxyTargetClassをtrueにするとどちらもCGLIB() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.CglibConfig.class)) {
            Object review = ctx.getBean(ReviewService.class);
            System.out.println("[proxyTargetClass=true] reviewService: " + describe(review));
            assertTrue(AopUtils.isCglibProxy(review));
            assertTrue(review instanceof ReviewServiceImpl);
        }
    }

    @Test
    void アドバイスの掛からないBeanはプロキシにならない() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.JdkConfig.class)) {
            Object roles = ctx.getBean(RoleHolder.class);
            Object log = ctx.getBean(AdviceLog.class);
            System.out.println("[proxyTargetClass=false] roleHolder: " + describe(roles));
            assertFalse(AopUtils.isAopProxy(roles));
            assertFalse(AopUtils.isAopProxy(log));
        }
    }

    @Test
    void JDKプロキシのとき実装クラスの型では注入できない() {
        var ex = assertThrows(BeanCreationException.class,
                () -> new AnnotationConfigApplicationContext(Configs.JdkWithImplConsumerConfig.class));
        Chain.print("impl type injection with JDK proxy", ex);
    }

    @Test
    void CGLIBなら実装クラスの型でも注入できる() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.CglibWithImplConsumerConfig.class)) {
            var consumer = ctx.getBean(Configs.ImplConsumer.class);
            System.out.println("[proxyTargetClass=true] injected impl: " + describe(consumer.service));
            assertEquals(ctx.getBean(ReviewService.class), consumer.service);
        }
    }

    @Test
    void EnableAspectJAutoProxyがないとAspectがBeanでもプロキシにならない() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.NoAutoProxyConfig.class)) {
            Object review = ctx.getBean(ReviewService.class);
            System.out.println("[no @EnableAspectJAutoProxy] reviewService: " + describe(review)
                    + ", aspect bean present: " + ctx.containsBean("reviewerOnlyAspect"));
            assertFalse(AopUtils.isAopProxy(review));
            assertEquals("R-0001:APPROVED", ((ReviewService) review).approve("R-0001")); // APPLICANT でも通る
        }
    }
}
