package com.example.loan.verify;

import java.util.ArrayList;
import java.util.List;

/** ラムダが呼ばれた順番を記録する。記録した内容は、そのまま標準出力にも出す。 */
final class Trace {

    private final List<String> events = new ArrayList<>();

    /** 記録して、受け取った値をそのまま返す（filter・map の中で使う）。 */
    <T> T log(String event, T value) {
        events.add(event);
        return value;
    }

    void add(String event) {
        events.add(event);
    }

    List<String> events() {
        return events;
    }

    void print(String no) {
        System.out.println("[" + no + "] " + events);
    }
}
