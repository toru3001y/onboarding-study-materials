package com.example.loan;

import java.time.LocalDate;

/** 備品の貸出（Entity に当たるもの）。note は null のことがある。 */
public record Loan(int id, String equipmentCode, String dept, String borrower, LoanStatus status,
        LocalDate loanedOn, String note) {
}
