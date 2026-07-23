package com.payment.account.api.command;

import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.OwnerType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

public final class AccountCommands {
    private AccountCommands() {
    }

    public record OpenAccountCommand(
            @Valid @NotNull WriteContext context,
            @NotNull OwnerType ownerType,
            @NotBlank @Size(max = 64) String ownerId,
            @NotNull AccountType accountType,
            @NotBlank @Size(min = 3, max = 3) String currency,
            @Size(max = 64) String businessDimension,
            @Size(max = 64) String subAccountDimension
    ) implements Serializable {
    }
}
