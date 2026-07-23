package com.payment.account.ledger.balance;

import com.payment.account.ledger.model.DebitCreditDirection;
import com.payment.account.ledger.model.DoubleEntryVoucher;
import com.payment.account.ledger.model.LedgerLine;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class DebitCreditBalanceValidator {
    public void validate(DoubleEntryVoucher voucher) {
        Map<String, BigDecimal> debits = new HashMap<>();
        Map<String, BigDecimal> credits = new HashMap<>();
        Set<Integer> sequences = new HashSet<>();
        for (LedgerLine line : voucher.lines()) {
            if (!sequences.add(line.sequence())) throw new UnbalancedVoucherException("duplicate line sequence: " + line.sequence());
            Map<String, BigDecimal> side = line.direction() == DebitCreditDirection.DEBIT ? debits : credits;
            side.merge(line.currency(), line.amount(), BigDecimal::add);
        }
        Set<String> currencies = new HashSet<>(debits.keySet());
        currencies.addAll(credits.keySet());
        for (String currency : currencies) {
            BigDecimal debit = debits.getOrDefault(currency, BigDecimal.ZERO);
            BigDecimal credit = credits.getOrDefault(currency, BigDecimal.ZERO);
            if (debit.compareTo(credit) != 0) {
                throw new UnbalancedVoucherException("voucher " + voucher.voucherNo() + " is unbalanced for " + currency + ": debit=" + debit + ", credit=" + credit);
            }
        }
    }
}
