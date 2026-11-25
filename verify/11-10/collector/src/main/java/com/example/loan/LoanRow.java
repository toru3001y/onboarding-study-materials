package com.example.loan;

/** 画面に返す1行（DTO に当たるもの）。 */
public record LoanRow(int id, String equipmentCode, String borrower, String statusLabel) {

    public static LoanRow from(Loan loan) {
        return new LoanRow(loan.id(), loan.equipmentCode(), loan.borrower(), label(loan.status()));
    }

    static String label(LoanStatus status) {
        return switch (status) {
            case REQUESTED -> "申込中";
            case LENT -> "貸出中";
            case RETURNED -> "返却済";
            case LOST -> "紛失";
        };
    }
}
