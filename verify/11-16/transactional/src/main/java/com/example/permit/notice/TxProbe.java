package com.example.permit.notice;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 実測用：メソッドの中でトランザクションが有効だったかを記録する。 */
@Component
public class TxProbe {

    private final List<String> entries = new ArrayList<>();

    public void record(String method) {
        entries.add(method + ":tx=" + TransactionSynchronizationManager.isActualTransactionActive());
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
