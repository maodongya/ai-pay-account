package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.OutboxEventEntity; // 发件箱事件实体
import java.util.Optional; // 可选值类型

public interface OutboxEventRepository extends CrudRepository<OutboxEventEntity> { // 发件箱事件仓储接口
    Optional<OutboxEventEntity> findByEventId(String eventId); // 按事件 ID 查询
} // 方法体/类结束
