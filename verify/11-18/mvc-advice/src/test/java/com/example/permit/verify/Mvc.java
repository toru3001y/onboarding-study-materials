package com.example.permit.verify;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.CharacterEncodingFilter;

import com.example.permit.trace.CallLog;
import com.example.permit.trace.FailingFilter;
import com.example.permit.trace.TraceFilter;

/** AppInitializer#getServletFilters と同じ順番で Filter を入れた MockMvc を作る。 */
final class Mvc {

    private Mvc() {
    }

    static MockMvc build(WebApplicationContext wac) {
        CallLog.clear();
        return MockMvcBuilders.webAppContextSetup(wac)
                .addFilters(new TraceFilter(), new CharacterEncodingFilter("UTF-8", true), new FailingFilter())
                .build();
    }

    static void printCalls(String label) {
        System.out.println("[calls] " + label + " => " + String.join(" | ", CallLog.snapshot()));
    }
}
