package com.example.permit.verify;

import java.nio.charset.StandardCharsets;

import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;

/** 実測用：応答をログに貼れる形で出力する。 */
final class Show {

    private Show() {
    }

    static MvcResult print(String label, MvcResult result) throws Exception {
        MockHttpServletResponse res = result.getResponse();
        Exception ex = result.getResolvedException();
        System.out.println("[" + label + "] status=" + res.getStatus()
                + ", errorMessage=" + res.getErrorMessage()
                + ", contentType=" + res.getContentType()
                + ", location=" + res.getHeader("Location")
                + ", allow=" + res.getHeader("Allow")
                + ", forwardedUrl=" + res.getForwardedUrl()
                + ", resolvedException=" + (ex == null ? null : ex.getClass().getName())
                + ", body=" + res.getContentAsString(StandardCharsets.UTF_8));
        if (ex != null) {
            System.out.println("[" + label + "] exception message: " + ex.getMessage());
        }
        return result;
    }
}
