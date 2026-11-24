package com.example.permit.review.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

import com.example.permit.review.AdviceLog;

/** status(..) に5種類のアドバイスを掛け、実行順を記録する。 */
@Aspect
@Component
public class TraceAspect {

    private final AdviceLog log;

    public TraceAspect(AdviceLog log) {
        this.log = log;
    }

    @Pointcut("execution(* com.example.permit.review.ReviewService.status(..))")
    void status() {
    }

    @Around("status()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        log.add("around:前");
        try {
            Object result = pjp.proceed();
            log.add("around:後（正常）");
            return result;
        } catch (Throwable e) {
            log.add("around:後（例外 " + e.getClass().getSimpleName() + "）");
            throw e;
        }
    }

    @Before("status()")
    public void before() {
        log.add("before");
    }

    @After("status()")
    public void after() {
        log.add("after");
    }

    @AfterReturning(pointcut = "status()", returning = "result")
    public void afterReturning(Object result) {
        log.add("afterReturning:" + result);
    }

    @AfterThrowing(pointcut = "status()", throwing = "ex")
    public void afterThrowing(Exception ex) {
        log.add("afterThrowing:" + ex.getClass().getSimpleName());
    }
}
