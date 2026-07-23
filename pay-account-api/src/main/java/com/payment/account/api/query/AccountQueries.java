package com.payment.account.api.query;

import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.OwnerType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;

public final class AccountQueries {
    private AccountQueries() {
    }

    public record AccountsByOwnerQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotNull OwnerType ownerType,
            @NotBlank @Size(max = 64) String ownerId,
            AccountType accountType,
            @Size(min = 3, max = 3) String currency
    ) implements Serializable {
    }

    public record BalanceQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotBlank @Size(max = 64) String accountNo,
            LocalDate accountingDate,
            @NotNull Consistency consistency
    ) implements Serializable {
    }

    public record AccountEntriesQuery(
            @NotBlank @Size(max = 64) String tenantId,
            @NotBlank @Size(max = 64) String accountNo,
            @NotNull Instant from,
            @NotNull Instant to,
            @Size(max = 256) String cursor,
            @Min(1) @Max(200) int limit
    ) implements Serializable {
    }

    public enum Consistency {
        STRONG,
        EVENTUAL
    }
}
