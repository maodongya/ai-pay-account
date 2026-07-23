package com.payment.account.domain.repository;

import com.payment.account.domain.entity.AccountBalanceEntity;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface AccountBalanceRepository extends CrudRepository<AccountBalanceEntity> {
    Optional<AccountBalanceEntity> findByAccountNo(String tenantId, String accountNo);
    boolean compareAndSet(String tenantId, String accountNo, long expectedVersion,
                          BigDecimal availableBalance, BigDecimal frozenBalance,
                          BigDecimal inTransitBalance, BigDecimal minimumAvailableBalance,
                          LocalDate lastTransactionDate, LocalDate accountingDate);
}
