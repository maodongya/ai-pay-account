package com.payment.account.api.query;

import com.payment.account.common.enums.BizType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDate;

public final class LedgerQueries {
    private LedgerQueries() {
    }

    public record VoucherQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotBlank @Size(max = 64) String voucherNo
    ) implements Serializable {
    }

    public record TrialBalanceQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotNull LocalDate accountingDate,
            @Size(min = 3, max = 3) String currency
    ) implements Serializable {
    }

    public record PostingByIdempotencyKeyQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotBlank @Size(max = 128) String bizNo,
            @NotNull BizType bizType
    ) implements Serializable {
    }

    public record PostingByTransactionNoQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotBlank @Size(max = 64) String transactionNo
    ) implements Serializable {
    }
}
