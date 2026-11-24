package com.example.permit.review;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

/** 比較用：InvocationTargetException を外さずに、そのまま投げてしまうハンドラ。 */
public class NaiveHandler implements InvocationHandler {

    private final Object target;

    public NaiveHandler(Object target) {
        this.target = target;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return method.invoke(target, args);
    }
}
