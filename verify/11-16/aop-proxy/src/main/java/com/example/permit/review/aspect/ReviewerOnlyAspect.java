package com.example.permit.review.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import com.example.permit.review.AdviceLog;
import com.example.permit.review.ReviewerOnly;
import com.example.permit.review.RoleHolder;

/** @ReviewerOnly の付いたメソッドの前に、役割を確かめる。 */
@Aspect
@Component
public class ReviewerOnlyAspect {

    private final RoleHolder roles;
    private final AdviceLog log;

    public ReviewerOnlyAspect(RoleHolder roles, AdviceLog log) {
        this.roles = roles;
        this.log = log;
    }

    @Around("@annotation(rule)")
    public Object check(ProceedingJoinPoint pjp, ReviewerOnly rule) throws Throwable {
        log.add("reviewerOnly:" + pjp.getSignature().getName());
        if (!"REVIEWER".equals(roles.getRole())) {
            throw new SecurityException(rule.value() + " は審査担当者だけが実行できます（role=" + roles.getRole() + "）");
        }
        return pjp.proceed();
    }
}
