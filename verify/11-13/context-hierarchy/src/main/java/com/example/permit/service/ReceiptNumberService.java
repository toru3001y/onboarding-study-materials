package com.example.permit.service;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Service;

/** 受付番号を採番する。インスタンスごとに連番を持つ。 */
@Service
public class ReceiptNumberService {

    private final AtomicInteger seq = new AtomicInteger();

    public ReceiptNumberService() {
        System.out.println("[verify] ReceiptNumberService created: @"
                + Integer.toHexString(System.identityHashCode(this)));
    }

    public String next() {
        return String.format("R-%04d", seq.incrementAndGet());
    }
}
