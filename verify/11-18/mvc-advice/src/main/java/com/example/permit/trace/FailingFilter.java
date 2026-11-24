package com.example.permit.trace;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/** 比較用：パスが /filter-error で終わるときだけ、DispatcherServlet より前で例外を投げる。 */
public class FailingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getRequestURI().endsWith("/filter-error")) {
            CallLog.record("failingFilter:throw");
            throw new IllegalStateException("thrown in FailingFilter");
        }
        chain.doFilter(request, response);
    }
}
