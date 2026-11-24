package com.example.permit.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;

/**
 * 修飾子も @Primary もないとき、引数名と Bean 名が一致する候補が選ばれるか。
 * 引数名をクラスファイルから取れるか（javac の -g / -parameters）で結果が変わるので、両方の場合を判定する。
 */
class NameFallbackTest {

    @Test
    void 引数名とBean名が一致する候補が選ばれる_引数名が取れなければNoUnique() throws Exception {
        var ctor = NamedParamNoticeService.class.getConstructor(NoticeSender.class);
        String[] names = new DefaultParameterNameDiscoverer().getParameterNames(ctor);
        System.out.println("parameter names seen by Spring: " + Arrays.toString(names));

        if (names != null) {
            try (var ctx = new AnnotationConfigApplicationContext(NamedParamNoticeService.class,
                    Configs.TwoSenders.class)) {
                assertEquals("postal", ctx.getBean(NamedParamNoticeService.class).channel());
                System.out.println("resolved: postal");
            }
        } else {
            var ex = assertThrows(UnsatisfiedDependencyException.class,
                    () -> new AnnotationConfigApplicationContext(NamedParamNoticeService.class,
                            Configs.TwoSenders.class));
            Chain.print("no-param-names", ex);
            assertInstanceOf(NoUniqueBeanDefinitionException.class, ex.getCause());
        }
    }
}
