package com.payment.account.domain.repository.impl;

import com.payment.account.domain.entity.OutboxEventEntity;
import com.payment.account.domain.mapper.OutboxEventMapper;
import com.payment.account.domain.repository.OutboxEventRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.Optional;

public class OutboxEventRepositoryImpl extends AbstractMybatisRepository<OutboxEventEntity> implements OutboxEventRepository {
    private final OutboxEventMapper typedMapper;
    public OutboxEventRepositoryImpl(OutboxEventMapper mapper) { super(mapper); this.typedMapper = mapper; }

    @Override public Optional<OutboxEventEntity> findByEventId(String eventId) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<OutboxEventEntity>()
            .eq(OutboxEventEntity::getEventId, eventId).last("LIMIT 1")));
    }
}
