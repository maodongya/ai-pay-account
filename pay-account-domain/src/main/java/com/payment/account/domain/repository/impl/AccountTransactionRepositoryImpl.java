package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountTransactionEntity;
import com.payment.account.domain.mapper.AccountTransactionMapper;
import com.payment.account.domain.repository.AccountTransactionRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Optional;

public class AccountTransactionRepositoryImpl extends AbstractMybatisRepository<AccountTransactionEntity> implements AccountTransactionRepository {
    private final AccountTransactionMapper typedMapper;
    public AccountTransactionRepositoryImpl(AccountTransactionMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<AccountTransactionEntity> findByBusinessKey(String tenantId, String bizNo, String bizType) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountTransactionEntity>()
            .eq(AccountTransactionEntity::getTenantId, tenantId).eq(AccountTransactionEntity::getBizNo, bizNo)
            .eq(AccountTransactionEntity::getBizType, bizType).last("LIMIT 1")));
    }

    @Override
    public Optional<AccountTransactionEntity> findByTransactionNo(String tenantId, String transactionNo) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountTransactionEntity>()
                .eq(AccountTransactionEntity::getTenantId, tenantId)
                .eq(AccountTransactionEntity::getTransactionNo, transactionNo)
                .last("LIMIT 1")));
    }
}
