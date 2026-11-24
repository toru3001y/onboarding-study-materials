package com.example.permit.trace;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/** 実測用：DispatcherServlet の前後で記録する Servlet Filter。 */
public class TraceFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        CallLog.record("filter:before " + request.getMethod() + " " + request.getRequestURI());
        try {
            chain.doFilter(request, response);
            CallLog.record("filter:after status=" + response.getStatus());
        }
        catch (ServletException | IOException | RuntimeException ex) {
            CallLog.record("filter:after exception=" + ex.getClass().getName());
            throw ex;
        }
    }
}
