package com.payment.account.common.exception;

import java.util.Objects;

public class BizException extends RuntimeException {
    private final AccountErrorCode errorCode;

    public BizException(AccountErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), null);
    }

    public BizException(AccountErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    public BizException(AccountErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    }

    public AccountErrorCode getErrorCode() {
        return errorCode;
    }

    public String getCode() {
        return errorCode.getCode();
    }

    public boolean isRetryable() {
        return errorCode.isRetryable();
    }
}
