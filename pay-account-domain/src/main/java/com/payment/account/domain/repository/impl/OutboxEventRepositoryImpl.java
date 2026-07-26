package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.OutboxEventEntity; // 发件箱事件实体
import com.payment.account.domain.mapper.OutboxEventMapper; // OutboxEvent Mapper
import com.payment.account.domain.repository.OutboxEventRepository; // 发件箱事件仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.util.List;
import java.util.Optional;

public class OutboxEventRepositoryImpl extends AbstractMybatisRepository<OutboxEventEntity> implements OutboxEventRepository { // 发件箱事件仓储 MyBatis 实现
    private final OutboxEventMapper typedMapper; // 强类型 Mapper
    public OutboxEventRepositoryImpl(OutboxEventMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override
    public Optional<OutboxEventEntity> findByEventId(String eventId) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<OutboxEventEntity>()
                .eq(OutboxEventEntity::getEventId, eventId).last("LIMIT 1")));
    }

    @Override
    public List<OutboxEventEntity> findPending(String tenantId, String topic, int limit) {
        return typedMapper.selectPending(tenantId, topic, limit);
    }

    @Override
    public boolean markSent(String tenantId, String eventId) {
        return typedMapper.markSent(tenantId, eventId) == 1;
    }

    @Override
    public boolean markFailed(String tenantId, String eventId, String error) {
        return typedMapper.markFailed(tenantId, eventId, truncate(error, 512)) == 1;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
