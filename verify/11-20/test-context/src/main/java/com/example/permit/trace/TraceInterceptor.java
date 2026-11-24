package com.example.permit.trace;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerInterceptor;

/** 実測用：Interceptor が掛かったことを、応答ヘッダー X-Trace で分かるようにする。 */
public class TraceInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        response.setHeader("X-Trace", "interceptor");
        return true;
    }
}
