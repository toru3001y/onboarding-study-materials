package com.example.permit.review;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ReviewServiceImpl implements ReviewService {

    @Override
    @ReviewerOnly("承認")
    public String approve(String receiptNo) {
        return receiptNo + ":APPROVED";
    }

    @Override
    public String reject(String receiptNo) {
        return receiptNo + ":REJECTED";
    }

    @Override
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
            results.add(this.approve(no)); // 自分自身のメソッドを直接呼ぶ
        }
        return results;
    }
}
