package com.payment.account.mq.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.account.api.command.WriteContext;
import com.payment.account.api.result.ApiResults.PostingResult;
import com.payment.account.common.id.IdGenerator;
import com.payment.account.domain.entity.OutboxEventEntity;
import com.payment.account.domain.repository.OutboxEventRepository;
import com.payment.account.mq.AccountTopics;
import com.payment.account.mq.message.PostingCommandEnvelope;
import com.payment.account.mq.message.PostingResultEnvelope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

@Component
public class PostingResultOutboxWriter {

    private static final String SCHEMA_VERSION = "1.0";
    private static final String AGGREGATE_TYPE = "POSTING";
    private static final String EVENT_VERSION = "1.0";
    private static final String STATUS_NEW = "NEW";

    private final OutboxEventRepository outboxEventRepository;
    private final IdGenerator idGenerator;
    private final ObjectMapper objectMapper;

    public PostingResultOutboxWriter(OutboxEventRepository outboxEventRepository,
                                       IdGenerator idGenerator,
                                       ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.idGenerator = idGenerator;
        this.objectMapper = objectMapper;
    }

    public void write(PostingCommandEnvelope command, PostingResult result) {
        WriteContext context = command.context();
        String eventId = "EVT" + idGenerator.nextStringId();
        PostingResultEnvelope envelope = new PostingResultEnvelope(
                SCHEMA_VERSION,
                eventId,
                command.messageId(),
                command.traceId(),
                Instant.now(),
                context,
                result);
        String payload = serialize(envelope);
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setTenantId(context.tenantId());
        entity.setEventId(eventId);
        entity.setAggregateType(AGGREGATE_TYPE);
        entity.setAggregateId(result.transactionNo() != null ? result.transactionNo() : context.bizNo());
        entity.setTopic(AccountTopics.POSTING_RESULT);
        entity.setTag(context.bizType().name());
        entity.setEventVersion(EVENT_VERSION);
        entity.setBusinessKey(businessKey(context));
        entity.setPayload(payload);
        entity.setPayloadDigest(digest(payload));
        entity.setStatus(STATUS_NEW);
        entity.setRetryCount(0);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        outboxEventRepository.save(entity);
    }

    private String serialize(PostingResultEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize posting result envelope", e);
        }
    }

    public static String businessKey(WriteContext context) {
        return context.tenantId() + ":" + context.bizNo() + ":" + context.bizType().name();
    }

    static String digest(String payload) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
