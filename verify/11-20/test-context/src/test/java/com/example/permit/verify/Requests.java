package com.example.permit.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 実測で使うリクエスト。 */
public final class Requests {

    private Requests() {
    }

    /** 3項目とも入力チェックに違反する登録。 */
    public static MockHttpServletRequestBuilder invalidRegister() {
        return post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"receiptNo\":\"X\",\"reviewDate\":null,\"reviewer\":\"\"}");
    }

    /** 入力チェックは通る登録。 */
    public static MockHttpServletRequestBuilder validRegister(String reviewer) {
        return post("/review-schedules").contentType(MediaType.APPLICATION_JSON)
                .content("{\"receiptNo\":\"R-0001\",\"reviewDate\":\"2026-11-20\",\"reviewer\":\"" + reviewer + "\"}");
    }
}
