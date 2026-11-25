package com.example.loan.service;

import java.sql.SQLException;

import com.example.loan.repository.LoanRepository;

/** Service 風。Repository の checked 例外を、原因を付けて unchecked 例外に包み直す。 */
public class LoanService {

    private final LoanRepository repository = new LoanRepository();

    public String borrowerOf(int loanId) {
        try {
            return repository.findBorrower(loanId);
        } catch (SQLException e) {
            throw new LoanServiceException("貸出 " + loanId + " の借りた人を取得できない", e);
        }
    }

    /** 悪い例：原因を付けずに包み直す。 */
    public String borrowerOfWithoutCause(int loanId) {
        try {
            return repository.findBorrower(loanId);
        } catch (SQLException e) {
            throw new LoanServiceException("貸出 " + loanId + " の借りた人を取得できない");
        }
    }

    /** 悪い例：握りつぶす。 */
    public String borrowerOfSwallowing(int loanId) {
        try {
            return repository.findBorrower(loanId);
        } catch (SQLException e) {
            return null;
        }
    }
}
