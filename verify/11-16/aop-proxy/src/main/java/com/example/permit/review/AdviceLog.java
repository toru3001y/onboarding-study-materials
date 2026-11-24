package com.example.permit.review;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/** 実測用：アドバイスが呼ばれた記録。 */
@Component
public class AdviceLog {

    private final List<String> entries = new ArrayList<>();

    public void add(String entry) {
        entries.add(entry);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
