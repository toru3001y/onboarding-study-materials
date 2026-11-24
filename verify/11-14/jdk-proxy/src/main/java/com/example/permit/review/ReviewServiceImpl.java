package com.example.permit.review;

import java.util.ArrayList;
import java.util.List;

public class ReviewServiceImpl implements ReviewService {

    @Override
    public String approve(String receiptNo) {
        return receiptNo + ":APPROVED";
    }

    @Override
    @ReviewerOnly("却下")
    public String reject(String receiptNo) {
        return receiptNo + ":REJECTED";
    }

    @Override
    @ReviewerOnlyNoRetention
    public String status(String receiptNo) {
        if (!receiptNo.startsWith("R-")) {
            throw new IllegalArgumentException("unknown receipt number: " + receiptNo);
        }
        return receiptNo + ":UNDER_REVIEW";
    }

    @Override
    public List<String> approveAll(List<String> receiptNos) {
        List<String> results = new ArrayList<>();
        for (String no : receiptNos) {
            results.add(this.approve(no)); // 自分自身のメソッドを直接呼ぶ（プロキシを通らない）
        }
        return results;
    }
}
