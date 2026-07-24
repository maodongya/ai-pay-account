package com.payment.account.domain.repository;

import com.payment.account.domain.entity.AccountTransactionEntity;
import java.util.Optional;

public interface AccountTransactionRepository extends CrudRepository<AccountTransactionEntity> {
    Optional<AccountTransactionEntity> findByBusinessKey(String tenantId, String bizNo, String bizType);

    Optional<AccountTransactionEntity> findByTransactionNo(String tenantId, String transactionNo);
}
