package com.example.loan.service;

/** Service 層の例外（unchecked）。 */
public class LoanServiceException extends RuntimeException {

    public LoanServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    /** 悪い例のために、原因を受け取らないコンストラクタも用意する。 */
    public LoanServiceException(String message) {
        super(message);
    }
}
