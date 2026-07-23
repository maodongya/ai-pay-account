package com.payment.account.common.id;

import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.OwnerType;

import java.util.Objects;

public final class AccountNoGenerator {
    private final IdGenerator idGenerator;

    public AccountNoGenerator(IdGenerator idGenerator) {
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
    }

    public String next(OwnerType ownerType, AccountType accountType) {
        Objects.requireNonNull(ownerType, "ownerType");
        Objects.requireNonNull(accountType, "accountType");
        return "%02d%03d%s".formatted(
                ownerType.getCode(),
                accountType.getCode(),
                idGenerator.nextStringId());
    }
}
