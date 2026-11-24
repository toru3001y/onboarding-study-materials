package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.example.permit.review.ReviewService;

class PointcutTest {

    @Test
    void 型名を書き間違えると起動エラー() {
        var ex = assertThrows(BeanCreationException.class,
                () -> new AnnotationConfigApplicationContext(Configs.TypoPointcutConfig.class));
        Chain.print("typo type name", ex);
    }

    @Test
    void ワイルドカードを含むパッケージ名の書き間違いは起動も成功し何も起きない() {
        try (var ctx = new AnnotationConfigApplicationContext(Configs.WildcardTypoPointcutConfig.class)) {
            // WildcardTypoAspect が動いていれば IllegalStateException になる
            assertEquals("R-0001:UNDER_REVIEW", ctx.getBean(ReviewService.class).status("R-0001"));
            System.out.println("wildcard typo pointcut: started, status returned normally");
        }
    }

    @Test
    void 対応していない指定子callは起動エラー() {
        var ex = assertThrows(BeanCreationException.class,
                () -> new AnnotationConfigApplicationContext(Configs.CallPointcutConfig.class));
        Chain.print("call designator", ex);
    }

    @Test
    void 括弧の閉じ忘れは起動エラー() {
        var ex = assertThrows(BeanCreationException.class,
                () -> new AnnotationConfigApplicationContext(Configs.SyntaxErrorPointcutConfig.class));
        Chain.print("syntax error", ex);
    }
}
