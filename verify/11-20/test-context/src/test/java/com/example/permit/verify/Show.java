package com.example.permit.verify;

import java.nio.charset.StandardCharsets;

import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;

/** 実測用：応答をログに貼れる形で出力する（11/18 と同じ）。 */
public final class Show {

    private Show() {
    }

    public static MvcResult print(String label, MvcResult result) throws Exception {
        MockHttpServletResponse res = result.getResponse();
        Exception ex = result.getResolvedException();
        System.out.println("[" + label + "] status=" + res.getStatus()
                + ", X-Trace=" + res.getHeader("X-Trace")
                + ", resolvedException=" + (ex == null ? null : ex.getClass().getSimpleName())
                + ", body=" + res.getContentAsString(StandardCharsets.UTF_8));
        return result;
    }
}
