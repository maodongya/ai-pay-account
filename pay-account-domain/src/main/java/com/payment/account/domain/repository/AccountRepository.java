package com.payment.account.domain.repository;

import com.payment.account.domain.entity.AccountEntity;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends CrudRepository<AccountEntity> {
    Optional<AccountEntity> findByAccountNo(String tenantId, String accountNo);

    List<AccountEntity> findByOwner(String tenantId, String ownerType, String ownerId,
                                    String accountType, String currency);
}
