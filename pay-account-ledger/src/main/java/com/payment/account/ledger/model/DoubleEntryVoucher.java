package com.payment.account.ledger.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record DoubleEntryVoucher(String tenantId, String voucherNo, String transactionNo,
                                 LocalDate accountingDate, String accountingPeriod,
                                 long ruleVersion, List<LedgerLine> lines) {
    public DoubleEntryVoucher {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(voucherNo, "voucherNo");
        Objects.requireNonNull(transactionNo, "transactionNo");
        Objects.requireNonNull(accountingDate, "accountingDate");
        Objects.requireNonNull(accountingPeriod, "accountingPeriod");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (lines.size() < 2) throw new IllegalArgumentException("a voucher requires at least two lines");
    }
}
