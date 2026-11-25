package com.example.permit.schedule;

/**
 * 業務エラーの基底クラス。messageCode は messages.properties のキー。
 * 新しい業務エラーは、このクラスのサブクラスとして作る（BusinessExceptionHandler が 409 に変換する）。
 */
public abstract class PermitBusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String messageCode;
    private final transient Object[] args;

    protected PermitBusinessException(String messageCode, Object... args) {
        super(messageCode);
        this.messageCode = messageCode;
        this.args = args.clone();
    }

    public String getMessageCode() {
        return messageCode;
    }

    public Object[] getArgs() {
        return args.clone();
    }
}
