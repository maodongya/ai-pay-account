package com.payment.account.common.enums;

/**
 * Account status and its default debit/credit permissions.
 */
public enum AccountStatus {
    INITIALIZING(false, false),
    ACTIVE(true, true),
    CREDIT_ONLY(true, false),
    DEBIT_ONLY(false, true),
    FROZEN(false, false),
    CLOSED(false, false);

    private final boolean creditAllowed;
    private final boolean debitAllowed;

    AccountStatus(boolean creditAllowed, boolean debitAllowed) {
        this.creditAllowed = creditAllowed;
        this.debitAllowed = debitAllowed;
    }

    public boolean isCreditAllowed() {
        return creditAllowed;
    }

    public boolean isDebitAllowed() {
        return debitAllowed;
    }
}
