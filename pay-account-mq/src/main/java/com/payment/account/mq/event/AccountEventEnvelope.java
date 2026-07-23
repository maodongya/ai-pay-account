package com.payment.account.mq.event;

import java.time.Instant;
import java.util.Map;

public record AccountEventEnvelope(
        String eventId,
        String eventType,
        String eventVersion,
        String aggregateId,
        String businessKey,
        String traceId,
        Instant occurredAt,
        Map<String, Object> payload
) {
}
