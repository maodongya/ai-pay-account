package com.payment.account.domain.repository;

import com.payment.account.domain.entity.AccountOwnerEntity;
import java.util.Optional;

public interface AccountOwnerRepository extends CrudRepository<AccountOwnerEntity> {
    Optional<AccountOwnerEntity> findByOwnerKey(String tenantId, String ownerType, String ownerId);
}
