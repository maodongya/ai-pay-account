package com.payment.account.mq.message;

import com.payment.account.api.command.WriteContext;
import java.time.Instant;
import java.util.Map;

public record PostingCommandEnvelope(
        String schemaVersion,
        String messageId,
        PostingCommandType commandType,
        String traceId,
        Instant sentAt,
        WriteContext context,
        Map<String, Object> payload
) {
    public PostingCommandEnvelope {
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}
