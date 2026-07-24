package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountEntryEntity;
import com.payment.account.domain.mapper.AccountEntryMapper;
import com.payment.account.domain.repository.AccountEntryRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class AccountEntryRepositoryImpl extends AbstractMybatisRepository<AccountEntryEntity> implements AccountEntryRepository {
    private final AccountEntryMapper typedMapper;
    public AccountEntryRepositoryImpl(AccountEntryMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override
    public List<AccountEntryEntity> findByAccountNo(String tenantId, String accountNo, Instant from, Instant to,
                                                    int limit) {
        LocalDateTime fromTime = LocalDateTime.ofInstant(from, ZoneOffset.UTC);
        LocalDateTime toTime = LocalDateTime.ofInstant(to, ZoneOffset.UTC);
        return typedMapper.selectList(new LambdaQueryWrapper<AccountEntryEntity>()
                .eq(AccountEntryEntity::getTenantId, tenantId)
                .eq(AccountEntryEntity::getAccountNo, accountNo)
                .ge(AccountEntryEntity::getPostedAt, fromTime)
                .le(AccountEntryEntity::getPostedAt, toTime)
                .orderByDesc(AccountEntryEntity::getPostedAt)
                .last("LIMIT " + Math.max(1, Math.min(limit, 200))));
    }

    @Override
    public List<AccountEntryEntity> findByTransactionNo(String tenantId, String transactionNo) {
        return typedMapper.selectList(new LambdaQueryWrapper<AccountEntryEntity>()
                .eq(AccountEntryEntity::getTenantId, tenantId)
                .eq(AccountEntryEntity::getTransactionNo, transactionNo)
                .orderByAsc(AccountEntryEntity::getEntrySeq));
    }
}
