package com.payment.account.ledger.balance;
public final class UnbalancedVoucherException extends IllegalArgumentException {
    public UnbalancedVoucherException(String message) { super(message); }
}
