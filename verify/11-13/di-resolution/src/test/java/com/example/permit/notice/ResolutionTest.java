package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ResolutionTest {

    @Test
    void コンストラクタが1つならAutowiredなしで注入される() {
        try (var ctx = new AnnotationConfigApplicationContext(NoticeService.class, Configs.OneSender.class)) {
            assertEquals("mail", ctx.getBean(NoticeService.class).channel());
        }
    }

    @Test
    void 候補が0個ならNoSuchBeanDefinitionException() {
        var ex = assertThrows(UnsatisfiedDependencyException.class,
                () -> new AnnotationConfigApplicationContext(NoticeService.class));
        Chain.print("none", ex);
        assertInstanceOf(NoSuchBeanDefinitionException.class, ex.getCause());
    }

    @Test
    void 候補が2個ならNoUniqueBeanDefinitionException() {
        var ex = assertThrows(UnsatisfiedDependencyException.class,
                () -> new AnnotationConfigApplicationContext(NoticeService.class, Configs.TwoSenders.class));
        Chain.print("two", ex);
        var cause = assertInstanceOf(NoUniqueBeanDefinitionException.class, ex.getCause());
        assertEquals(2, cause.getNumberOfBeansFound());
    }

    @Test
    void Primaryが付いたBeanが選ばれる() {
        try (var ctx = new AnnotationConfigApplicationContext(NoticeService.class, Configs.PrimaryMail.class)) {
            assertEquals("mail", ctx.getBean(NoticeService.class).channel());
        }
    }

    @Test
    void QualifierはPrimaryより優先される() {
        try (var ctx = new AnnotationConfigApplicationContext(QualifiedNoticeService.class,
                Configs.PrimaryMailAndQualifiedPostal.class)) {
            assertEquals("postal", ctx.getBean(QualifiedNoticeService.class).channel());
        }
    }

    @Test
    void Qualifierの値に一致する候補がなければNoSuchBeanDefinitionException() {
        // TwoSenders の Bean 名は mailNoticeSender と postalNoticeSender。"postal" という名前も修飾子もない
        var ex = assertThrows(UnsatisfiedDependencyException.class,
                () -> new AnnotationConfigApplicationContext(QualifiedNoticeService.class, Configs.TwoSenders.class));
        Chain.print("qualifier-miss", ex);
        assertInstanceOf(NoSuchBeanDefinitionException.class, ex.getCause());
    }

    @Test
    void Primaryが2つならNoUniqueBeanDefinitionException() {
        var ex = assertThrows(UnsatisfiedDependencyException.class,
                () -> new AnnotationConfigApplicationContext(NoticeService.class, Configs.TwoPrimaries.class));
        Chain.print("two-primaries", ex);
        assertInstanceOf(NoUniqueBeanDefinitionException.class, ex.getCause());
    }
}
