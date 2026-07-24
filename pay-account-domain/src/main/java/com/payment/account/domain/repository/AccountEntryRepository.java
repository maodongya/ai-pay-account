package com.payment.account.domain.repository;

import com.payment.account.domain.entity.AccountEntryEntity;
import java.time.Instant;
import java.util.List;

public interface AccountEntryRepository extends CrudRepository<AccountEntryEntity> {
    List<AccountEntryEntity> findByAccountNo(String tenantId, String accountNo, Instant from, Instant to, int limit);

    List<AccountEntryEntity> findByTransactionNo(String tenantId, String transactionNo);
}
