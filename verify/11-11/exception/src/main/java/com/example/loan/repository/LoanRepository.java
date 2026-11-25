package com.example.loan.repository;

import java.sql.SQLException;

/** Repository 風。DB の代わりに、決まった ID で SQLException（checked）を投げる。 */
public class LoanRepository {

    public String findBorrower(int loanId) throws SQLException {
        if (loanId == 99) {
            throw new SQLException("connection refused", "08001");
        }
        return lookup(loanId);
    }

    private String lookup(int loanId) {
        String[] borrowers = { "山田", "鈴木", "佐藤" };
        return borrowers[loanId];   // 範囲外の ID で ArrayIndexOutOfBoundsException（unchecked）
    }
}
