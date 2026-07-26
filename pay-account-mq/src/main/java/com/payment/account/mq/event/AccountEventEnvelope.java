package com.payment.account.mq.event; // 账务事件信封所在包

import java.time.Instant; // 事件发生时刻
import java.util.Map; // 事件载荷键值对

public record AccountEventEnvelope( // 账务领域事件统一信封结构
        String eventId, // 事件唯一标识
        String eventType, // 事件类型名称
        String eventVersion, // 事件 schema 版本
        String aggregateId, // 聚合根标识（如账户号）
        String businessKey, // 业务幂等键
        String traceId, // 链路追踪 ID
        Instant occurredAt, // 业务发生时间
        Map<String, Object> payload // 事件业务载荷
) {
}
