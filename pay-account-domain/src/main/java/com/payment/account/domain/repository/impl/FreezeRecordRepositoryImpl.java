package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.FreezeRecordEntity;
import com.payment.account.domain.mapper.FreezeRecordMapper;
import com.payment.account.domain.repository.FreezeRecordRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Optional;

public class FreezeRecordRepositoryImpl extends AbstractMybatisRepository<FreezeRecordEntity> implements FreezeRecordRepository {
    private final FreezeRecordMapper typedMapper;
    public FreezeRecordRepositoryImpl(FreezeRecordMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<FreezeRecordEntity> findByFreezeNo(String tenantId, String freezeNo) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<FreezeRecordEntity>()
            .eq(FreezeRecordEntity::getTenantId, tenantId).eq(FreezeRecordEntity::getFreezeNo, freezeNo).last("LIMIT 1")));
    }
}
