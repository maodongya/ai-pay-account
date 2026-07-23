package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.AccountOwnerEntity;
import com.payment.account.domain.mapper.AccountOwnerMapper;
import com.payment.account.domain.repository.AccountOwnerRepository;

public class AccountOwnerRepositoryImpl extends AbstractMybatisRepository<AccountOwnerEntity> implements AccountOwnerRepository {
    private final AccountOwnerMapper typedMapper;
    public AccountOwnerRepositoryImpl(AccountOwnerMapper mapper) { super(mapper); this.typedMapper = mapper; }

}
