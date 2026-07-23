package com.payment.account.ledger.model;

import java.math.BigDecimal;
import java.util.Objects;

public record LedgerLine(int sequence, String accountEntryId, String subjectCode,
                         DebitCreditDirection direction, BigDecimal amount, String currency) {
    public LedgerLine {
        if (sequence <= 0) throw new IllegalArgumentException("sequence must be positive");
        Objects.requireNonNull(subjectCode, "subjectCode");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() <= 0) throw new IllegalArgumentException("amount must be positive");
        currency = currency.toUpperCase();
    }
}
