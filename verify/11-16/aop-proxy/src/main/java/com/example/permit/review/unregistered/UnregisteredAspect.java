package com.example.permit.review.unregistered;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;

/** 比較用：@Aspect だけで @Component を付けていない。スキャンしても Bean にならない。 */
@Aspect
public class UnregisteredAspect {

    @Before("execution(* com.example.permit.review.ReviewService.*(..))")
    public void before() {
        throw new IllegalStateException("UnregisteredAspect が動いた");
    }
}
