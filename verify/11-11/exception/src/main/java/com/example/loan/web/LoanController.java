package com.example.loan.web;

import com.example.loan.service.LoanService;
import com.example.loan.service.LoanServiceException;

/** Controller 風。Service の例外を、画面向けの例外に包み直す。 */
public class LoanController {

    private final LoanService service = new LoanService();

    public String show(int loanId) {
        try {
            return "借りた人：" + service.borrowerOf(loanId);
        } catch (LoanServiceException e) {
            throw new IllegalStateException("貸出の画面を表示できない", e);
        }
    }

    public String showWithoutCause(int loanId) {
        return "借りた人：" + service.borrowerOfWithoutCause(loanId);
    }

    public String showSwallowing(int loanId) {
        String borrower = service.borrowerOfSwallowing(loanId);
        return "借りた人：" + borrower.trim();
    }
}
