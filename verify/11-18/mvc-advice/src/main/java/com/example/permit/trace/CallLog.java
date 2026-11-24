package com.example.permit.trace;

import java.util.ArrayList;
import java.util.List;

/** 実測用：Filter・Interceptor・Controller・例外ハンドラーが呼ばれた順番を記録し、標準出力にも出す。 */
public final class CallLog {

    private static final List<String> CALLS = new ArrayList<>();

    private CallLog() {
    }

    public static synchronized void record(String call) {
        CALLS.add(call);
        System.out.println("[trace] " + call);
    }

    public static synchronized List<String> snapshot() {
        return List.copyOf(CALLS);
    }

    public static synchronized void clear() {
        CALLS.clear();
    }
}
