package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.LedgerEntryEntity;
import com.payment.account.domain.mapper.LedgerEntryMapper;
import com.payment.account.domain.repository.LedgerEntryRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.List;

public class LedgerEntryRepositoryImpl extends AbstractMybatisRepository<LedgerEntryEntity> implements LedgerEntryRepository {
    private final LedgerEntryMapper typedMapper;
    public LedgerEntryRepositoryImpl(LedgerEntryMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public List<LedgerEntryEntity> findByVoucherNo(String tenantId, String voucherNo) {
        return typedMapper.selectList(new LambdaQueryWrapper<LedgerEntryEntity>()
            .eq(LedgerEntryEntity::getTenantId, tenantId).eq(LedgerEntryEntity::getVoucherNo, voucherNo)
            .orderByAsc(LedgerEntryEntity::getEntrySeq));
    }
}
