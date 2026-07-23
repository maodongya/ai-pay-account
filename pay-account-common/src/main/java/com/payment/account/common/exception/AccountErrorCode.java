package com.payment.account.common.exception;

public enum AccountErrorCode {
    INVALID_ARGUMENT("ACC-4000", false, "Invalid request"),
    INVALID_AMOUNT("ACC-4001", false, "Invalid amount"),
    INVALID_CURRENCY("ACC-4002", false, "Invalid currency"),
    IDEMPOTENCY_CONFLICT("ACC-4003", false, "Idempotency key was reused with different content"),
    ACCOUNT_NOT_FOUND("ACC-4040", false, "Account not found"),
    TRANSACTION_NOT_FOUND("ACC-4041", false, "Transaction not found"),
    ACCOUNT_STATUS_NOT_ALLOWED("ACC-4090", false, "Account status does not allow this operation"),
    INSUFFICIENT_BALANCE("ACC-4091", false, "Insufficient balance"),
    FREEZE_AMOUNT_EXCEEDED("ACC-4092", false, "Requested amount exceeds remaining frozen amount"),
    POSTING_RULE_NOT_FOUND("ACC-4220", false, "Posting rule not found"),
    UNBALANCED_POSTING("ACC-5001", false, "Posting is not balanced"),
    CONCURRENT_UPDATE("ACC-5030", true, "Concurrent account update"),
    SERVICE_BUSY("ACC-5031", true, "Account service is temporarily busy"),
    RESULT_UNKNOWN("ACC-5200", true, "Posting result is unknown"),
    INTERNAL_ERROR("ACC-5000", false, "Internal account error");

    private final String code;
    private final boolean retryable;
    private final String defaultMessage;

    AccountErrorCode(String code, boolean retryable, String defaultMessage) {
        this.code = code;
        this.retryable = retryable;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
