package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountEntryEntity;
import com.payment.account.domain.mapper.AccountEntryMapper;
import com.payment.account.domain.repository.AccountEntryRepository;

public class AccountEntryRepositoryImpl extends AbstractMybatisRepository<AccountEntryEntity> implements AccountEntryRepository {
    private final AccountEntryMapper typedMapper;
    public AccountEntryRepositoryImpl(AccountEntryMapper mapper) { super(mapper); this.typedMapper = mapper; }

}
