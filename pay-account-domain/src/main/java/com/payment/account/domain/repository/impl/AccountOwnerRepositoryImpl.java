package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountOwnerEntity;
import com.payment.account.domain.mapper.AccountOwnerMapper;
import com.payment.account.domain.repository.AccountOwnerRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Optional;

public class AccountOwnerRepositoryImpl extends AbstractMybatisRepository<AccountOwnerEntity> implements AccountOwnerRepository {
    private final AccountOwnerMapper typedMapper;
    public AccountOwnerRepositoryImpl(AccountOwnerMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override
    public Optional<AccountOwnerEntity> findByOwnerKey(String tenantId, String ownerType, String ownerId) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountOwnerEntity>()
                .eq(AccountOwnerEntity::getTenantId, tenantId)
                .eq(AccountOwnerEntity::getOwnerType, ownerType)
                .eq(AccountOwnerEntity::getOwnerId, ownerId)
                .last("LIMIT 1")));
    }
}
