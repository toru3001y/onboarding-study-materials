package com.example.permit.verify.cache;

import org.springframework.context.ApplicationContext;

/** 実測用：テストクラスが受け取ったコンテキストを、ログに貼れる形で出す。 */
final class Ctx {

    private Ctx() {
    }

    static void print(Class<?> testClass, ApplicationContext ctx) {
        ApplicationContext parent = ctx.getParent();
        System.out.println("[ctx] " + testClass.getSimpleName()
                + " -> context=" + System.identityHashCode(ctx)
                + " (" + ctx.getClass().getSimpleName() + ")"
                + ", parent=" + (parent == null ? null : System.identityHashCode(parent)));
    }
}
