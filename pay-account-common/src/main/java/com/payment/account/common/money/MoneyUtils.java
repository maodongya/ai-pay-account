package com.payment.account.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

public final class MoneyUtils {
    public static final int MAX_SCALE = 4;
    public static final int MAX_PRECISION = 20;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    private MoneyUtils() {
    }

    public static BigDecimal normalize(BigDecimal amount, String currencyCode) {
        Objects.requireNonNull(amount, "amount");
        String normalizedCurrency = normalizeCurrency(currencyCode);
        int currencyScale = Currency.getInstance(normalizedCurrency).getDefaultFractionDigits();
        int scale = currencyScale < 0 ? MAX_SCALE : Math.min(currencyScale, MAX_SCALE);
        BigDecimal normalized = amount.setScale(scale, ROUNDING_MODE);
        if (normalized.precision() > MAX_PRECISION) {
            throw new IllegalArgumentException("Amount precision exceeds " + MAX_PRECISION);
        }
        return normalized;
    }

    public static BigDecimal requirePositive(BigDecimal amount, String currencyCode) {
        BigDecimal normalized = normalize(amount, currencyCode);
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        return normalized;
    }

    public static BigDecimal requireNonNegative(BigDecimal amount, String currencyCode) {
        BigDecimal normalized = normalize(amount, currencyCode);
        if (normalized.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must not be negative");
        }
        return normalized;
    }

    public static String normalizeCurrency(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            throw new IllegalArgumentException("Currency is required");
        }
        String normalized = currencyCode.trim().toUpperCase(Locale.ROOT);
        Currency.getInstance(normalized);
        return normalized;
    }
}
