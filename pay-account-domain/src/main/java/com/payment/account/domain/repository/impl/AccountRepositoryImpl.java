package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountEntity;
import com.payment.account.domain.mapper.AccountMapper;
import com.payment.account.domain.repository.AccountRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Optional;

public class AccountRepositoryImpl extends AbstractMybatisRepository<AccountEntity> implements AccountRepository {
    private final AccountMapper typedMapper;
    public AccountRepositoryImpl(AccountMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<AccountEntity> findByAccountNo(String tenantId, String accountNo) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountEntity>()
            .eq(AccountEntity::getTenantId, tenantId).eq(AccountEntity::getAccountNo, accountNo).last("LIMIT 1")));
    }
}
