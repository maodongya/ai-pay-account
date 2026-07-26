package com.payment.account.mq.message;

import com.payment.account.api.command.WriteContext;
import com.payment.account.api.result.ApiResults.PostingResult;
import java.time.Instant;

public record PostingResultEnvelope(
        String schemaVersion,
        String eventId,
        String messageId,
        String traceId,
        Instant occurredAt,
        WriteContext context,
        PostingResult result
) {
}
