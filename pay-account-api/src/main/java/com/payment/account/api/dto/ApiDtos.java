package com.payment.account.api.dto;

import com.payment.account.common.enums.AccountStatus;
import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.BalanceBucket;
import com.payment.account.common.enums.BizType;
import com.payment.account.common.enums.EntryDirection;
import com.payment.account.common.enums.OwnerType;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record AccountDto(
            String tenantId,
            String accountNo,
            OwnerType ownerType,
            String ownerId,
            AccountType accountType,
            String currency,
            AccountStatus status,
            Instant openedAt
    ) implements Serializable {
    }

    public record BalanceDto(
            String accountNo,
            String currency,
            BigDecimal total,
            BigDecimal available,
            BigDecimal frozen,
            BigDecimal inTransit,
            long version,
            LocalDate accountingDate,
            Instant dataAt,
            String consistency
    ) implements Serializable {
    }

    public record AccountEntryDto(
            String entryNo,
            String transactionNo,
            String voucherNo,
            String accountNo,
            String bizNo,
            BizType bizType,
            EntryDirection direction,
            BalanceBucket balanceBucket,
            BigDecimal amount,
            String currency,
            BigDecimal beforeBalance,
            BigDecimal afterBalance,
            String counterpartyAccountNo,
            String summary,
            LocalDate accountingDate,
            Instant createdAt
    ) implements Serializable {
    }

    public record LedgerEntryDto(
            String entryNo,
            int sequence,
            String accountNo,
            String subjectCode,
            EntryDirection direction,
            BigDecimal amount,
            String currency,
            BalanceBucket balanceBucket,
            String summary
    ) implements Serializable {
    }

    public record VoucherDto(
            String voucherNo,
            String transactionNo,
            String requestId,
            String bizNo,
            BizType bizType,
            String eventType,
            LocalDate accountingDate,
            String status,
            String originalVoucherNo,
            String ruleVersion,
            List<LedgerEntryDto> entries,
            Instant postedAt
    ) implements Serializable {
        public VoucherDto {
            entries = entries == null ? List.of() : List.copyOf(entries);
        }
    }
}
