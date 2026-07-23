package com.payment.account.common.money;

import java.io.Serializable;
import java.math.BigDecimal;

public record Money(BigDecimal amount, String currency) implements Serializable {
    public Money {
        currency = MoneyUtils.normalizeCurrency(currency);
        amount = MoneyUtils.normalize(amount, currency);
    }

    public static Money positive(BigDecimal amount, String currency) {
        return new Money(MoneyUtils.requirePositive(amount, currency), currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    private void requireSameCurrency(Money other) {
        if (other == null || !currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch");
        }
    }
}
