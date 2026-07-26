package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.OutboxEventEntity; // 发件箱事件实体
import com.payment.account.domain.mapper.OutboxEventMapper; // OutboxEvent Mapper
import com.payment.account.domain.repository.OutboxEventRepository; // 发件箱事件仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.util.Optional; // 可选值类型

public class OutboxEventRepositoryImpl extends AbstractMybatisRepository<OutboxEventEntity> implements OutboxEventRepository { // 发件箱事件仓储 MyBatis 实现
    private final OutboxEventMapper typedMapper; // 强类型 Mapper
    public OutboxEventRepositoryImpl(OutboxEventMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override public Optional<OutboxEventEntity> findByEventId(String eventId) { // 按事件 ID 查询
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<OutboxEventEntity>() // 包装查询结果为 Optional
            .eq(OutboxEventEntity::getEventId, eventId).last("LIMIT 1"))); // 匹配事件 ID
    } // 方法体/类结束
} // 方法体/类结束
