package com.example.permit.trace;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.lang.Nullable;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * 実測用：3つのメソッドが呼ばれた順番を記録する Interceptor。
 * name が "B" のものだけ、リクエストヘッダーで振る舞いを変える。
 * <ul>
 * <li>X-Fail: pre … preHandle で例外を投げる</li>
 * <li>X-Stop: true … preHandle で 403 を設定して false を返す</li>
 * </ul>
 * name が "A" のものは、postHandle でヘッダー X-Post-Handle を足そうとする（応答が確定済みかを記録する）。
 */
public class TraceInterceptor implements HandlerInterceptor {

    private final String name;

    public TraceInterceptor(String name) {
        this.name = name;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        CallLog.record(name + ".preHandle handler=" + handler.getClass().getSimpleName());
        if ("B".equals(name) && "pre".equals(request.getHeader("X-Fail"))) {
            throw new IllegalStateException("thrown in " + name + ".preHandle");
        }
        if ("B".equals(name) && "true".equals(request.getHeader("X-Stop"))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
            @Nullable ModelAndView modelAndView) {
        CallLog.record(name + ".postHandle committed=" + response.isCommitted());
        if ("A".equals(name)) {
            response.setHeader("X-Post-Handle", "set-in-postHandle");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            @Nullable Exception ex) {
        CallLog.record(name + ".afterCompletion ex=" + (ex == null ? null : ex.getClass().getName()));
    }
}
