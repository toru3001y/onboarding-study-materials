package com.example.permit.review;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * プロキシ経由の呼び出しを受け取り、@ReviewerOnly が付いたメソッドなら役割を確かめてから本物を呼ぶ。
 */
public class ReviewerOnlyHandler implements InvocationHandler {

    private final Object target;
    private final String role;
    private final boolean lookAtTargetMethod;
    private final List<String> calls; // 実測用：ハンドラに来たメソッド名を記録する

    /**
     * @param lookAtTargetMethod false なら invoke に渡された Method（インターフェースのメソッド）だけを見る。
     *                           true なら実装クラスの同じメソッドも見る。
     */
    public ReviewerOnlyHandler(Object target, String role, boolean lookAtTargetMethod, List<String> calls) {
        this.target = target;
        this.role = role;
        this.lookAtTargetMethod = lookAtTargetMethod;
        this.calls = calls;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        calls.add(method.getDeclaringClass().getSimpleName() + "#" + method.getName());

        ReviewerOnly rule = findRule(method);
        if (rule != null && !"REVIEWER".equals(role)) {
            throw new SecurityException(rule.value() + " は審査担当者だけが実行できます（role=" + role + "）");
        }
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause(); // 本物が投げた例外を、そのまま呼び出し元に返す
        }
    }

    private ReviewerOnly findRule(Method method) throws NoSuchMethodException {
        ReviewerOnly rule = method.getAnnotation(ReviewerOnly.class);
        if (rule == null && lookAtTargetMethod && method.getDeclaringClass() != Object.class) {
            Method impl = target.getClass().getMethod(method.getName(), method.getParameterTypes());
            rule = impl.getAnnotation(ReviewerOnly.class);
        }
        return rule;
    }
}
