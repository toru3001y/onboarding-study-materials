package com.example.permit.verify;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;

import com.example.permit.review.ReviewServiceImpl;

/** 実測用の設定クラス。com.example.permit.review の外に置き、スキャンに拾われないようにしている。 */
final class Configs {

    private Configs() {
    }

    /** 既定（proxyTargetClass = false）。 */
    @Configuration
    @EnableAspectJAutoProxy
    @ComponentScan("com.example.permit.review")
    static class JdkConfig {
    }

    @Configuration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @ComponentScan("com.example.permit.review")
    static class CglibConfig {
    }

    /** @EnableAspectJAutoProxy を書き忘れた。 */
    @Configuration
    @ComponentScan("com.example.permit.review")
    static class NoAutoProxyConfig {
    }

    /** 実装クラスの型で受け取る Bean。 */
    static class ImplConsumer {
        final ReviewServiceImpl service;

        ImplConsumer(ReviewServiceImpl service) {
            this.service = service;
        }
    }

    @Configuration
    @Import({ JdkConfig.class, ImplConsumer.class })
    static class JdkWithImplConsumerConfig {
    }

    @Configuration
    @Import({ CglibConfig.class, ImplConsumer.class })
    static class CglibWithImplConsumerConfig {
    }

    /** 型名を書き間違えたポイントカット（ReviewServce）。 */
    @Aspect
    static class TypoAspect {
        @Before("execution(* com.example.permit.review.ReviewServce.*(..))")
        public void before() {
            throw new IllegalStateException("TypoAspect が動いた");
        }
    }

    @Configuration
    @Import(JdkConfig.class)
    static class TypoPointcutConfig {
        @Bean
        TypoAspect typoAspect() {
            return new TypoAspect();
        }
    }

    /** ワイルドカードを含むパッケージ名を書き間違えたポイントカット（reveiw）。 */
    @Aspect
    static class WildcardTypoAspect {
        @Before("execution(* com.example.permit.reveiw..*.*(..))")
        public void before() {
            throw new IllegalStateException("WildcardTypoAspect が動いた");
        }
    }

    @Configuration
    @Import(JdkConfig.class)
    static class WildcardTypoPointcutConfig {
        @Bean
        WildcardTypoAspect wildcardTypoAspect() {
            return new WildcardTypoAspect();
        }
    }

    /** Spring AOP が対応していない指定子（call）。 */
    @Aspect
    static class CallAspect {
        @Before("call(* com.example.permit.review.ReviewService.*(..))")
        public void before() {
        }
    }

    @Configuration
    @Import(JdkConfig.class)
    static class CallPointcutConfig {
        @Bean
        CallAspect callAspect() {
            return new CallAspect();
        }
    }

    /** 括弧を閉じ忘れたポイントカット。 */
    @Aspect
    static class SyntaxErrorAspect {
        @Before("execution(* com.example.permit.review.ReviewService.*(..)")
        public void before() {
        }
    }

    @Configuration
    @Import(JdkConfig.class)
    static class SyntaxErrorPointcutConfig {
        @Bean
        SyntaxErrorAspect syntaxErrorAspect() {
            return new SyntaxErrorAspect();
        }
    }
}
