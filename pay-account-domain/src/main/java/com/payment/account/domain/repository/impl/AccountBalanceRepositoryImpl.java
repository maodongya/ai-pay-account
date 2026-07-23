package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountBalanceEntity;
import com.payment.account.domain.mapper.AccountBalanceMapper;
import com.payment.account.domain.repository.AccountBalanceRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public class AccountBalanceRepositoryImpl extends AbstractMybatisRepository<AccountBalanceEntity> implements AccountBalanceRepository {
    private final AccountBalanceMapper typedMapper;
    public AccountBalanceRepositoryImpl(AccountBalanceMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<AccountBalanceEntity> findByAccountNo(String tenantId, String accountNo) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountBalanceEntity>()
            .eq(AccountBalanceEntity::getTenantId, tenantId).eq(AccountBalanceEntity::getAccountNo, accountNo).last("LIMIT 1")));
    }
    @Override public boolean compareAndSet(String tenantId, String accountNo, long expectedVersion,
            BigDecimal availableBalance, BigDecimal frozenBalance, BigDecimal inTransitBalance,
            BigDecimal minimumAvailableBalance, LocalDate lastTransactionDate, LocalDate accountingDate) {
        return typedMapper.updateBalancesCas(tenantId, accountNo, expectedVersion, availableBalance,
            frozenBalance, inTransitBalance, minimumAvailableBalance, lastTransactionDate, accountingDate) == 1;
    }
}
