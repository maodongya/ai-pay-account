package com.payment.account.ledger.rule;

import java.util.Map;
import java.util.Objects;

public final class DefaultSubjectMapping implements SubjectMapping {
    private final Map<String, String> mappings;
    public DefaultSubjectMapping() {
        this(Map.of(
            "USER_BALANCE", SubjectCodes.USER_RECEIPTS_IN_ADVANCE,
            "MERCHANT_PAYABLE", SubjectCodes.MERCHANT_PAYABLE,
            "MERCHANT_PAYABLE_SUSPENSE", SubjectCodes.MERCHANT_PAYABLE_SUSPENSE,
            "CHANNEL_RESERVE", SubjectCodes.CHANNEL_RESERVE,
            "PLATFORM_BANK", SubjectCodes.BANK_DEPOSIT,
            "SETTLEMENT_CLEARING", SubjectCodes.SETTLEMENT_CLEARING));
    }
    public DefaultSubjectMapping(Map<String, String> mappings) { this.mappings = Map.copyOf(mappings); }
    @Override public String subjectFor(String accountType) {
        String subject = mappings.get(Objects.requireNonNull(accountType, "accountType"));
        if (subject == null) throw new IllegalArgumentException("no subject mapping for account type: " + accountType);
        return subject;
    }
}
