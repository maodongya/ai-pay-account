package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountEntity;
import com.payment.account.domain.mapper.AccountMapper;
import com.payment.account.domain.repository.AccountRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.List;
import java.util.Optional;

public class AccountRepositoryImpl extends AbstractMybatisRepository<AccountEntity> implements AccountRepository {
    private final AccountMapper typedMapper;
    public AccountRepositoryImpl(AccountMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<AccountEntity> findByAccountNo(String tenantId, String accountNo) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountEntity>()
            .eq(AccountEntity::getTenantId, tenantId).eq(AccountEntity::getAccountNo, accountNo).last("LIMIT 1")));
    }

    @Override
    public List<AccountEntity> findByOwner(String tenantId, String ownerType, String ownerId,
                                           String accountType, String currency) {
        LambdaQueryWrapper<AccountEntity> wrapper = new LambdaQueryWrapper<AccountEntity>()
                .eq(AccountEntity::getTenantId, tenantId)
                .eq(AccountEntity::getOwnerType, ownerType)
                .eq(AccountEntity::getOwnerId, ownerId);
        if (accountType != null) {
            wrapper.eq(AccountEntity::getAccountType, accountType);
        }
        if (currency != null) {
            wrapper.eq(AccountEntity::getCurrency, currency);
        }
        return typedMapper.selectList(wrapper);
    }
}
