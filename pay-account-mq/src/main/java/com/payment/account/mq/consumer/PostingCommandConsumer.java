package com.payment.account.mq.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.account.common.exception.BizException;
import com.payment.account.mq.AccountTopics;
import com.payment.account.mq.message.PostingCommandEnvelope;
import com.payment.account.mq.service.PostingMqService;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "pay.account.mq", name = "enabled", havingValue = "true")
@RocketMQMessageListener(
        topic = AccountTopics.POSTING_COMMAND,
        consumerGroup = "pay-account-posting-consumer",
        consumeMode = ConsumeMode.CONCURRENTLY,
        consumeThreadNumber = 8,
        consumeThreadMax = 16)
public class PostingCommandConsumer implements RocketMQListener<String> {

    private static final Logger log = LoggerFactory.getLogger(PostingCommandConsumer.class);

    private final PostingMqService postingMqService;
    private final ObjectMapper objectMapper;

    public PostingCommandConsumer(PostingMqService postingMqService, ObjectMapper objectMapper) {
        this.postingMqService = postingMqService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(String body) {
        PostingCommandEnvelope envelope = null;
        try {
            envelope = parse(body);
            if (envelope.traceId() != null) {
                MDC.put("traceId", envelope.traceId());
            }
            if (envelope.context() != null && envelope.context().requestId() != null) {
                MDC.put("requestId", envelope.context().requestId());
            }
            postingMqService.accept(envelope);
            log.info("MQ posting accepted messageId={} bizNo={} commandType={}",
                    envelope.messageId(),
                    envelope.context().bizNo(),
                    envelope.commandType());
        } catch (BizException e) {
            String messageId = envelope != null ? envelope.messageId() : "unknown";
            if (e.isRetryable()) {
                log.warn("MQ posting retryable failure messageId={} code={}", messageId, e.getCode(), e);
                throw e;
            }
            log.warn("MQ posting rejected messageId={} code={} msg={}", messageId, e.getCode(), e.getMessage());
        } finally {
            MDC.remove("traceId");
            MDC.remove("requestId");
        }
    }

    private PostingCommandEnvelope parse(String body) {
        try {
            return objectMapper.readValue(body, PostingCommandEnvelope.class);
        } catch (Exception e) {
            throw new BizException(
                    com.payment.account.common.exception.AccountErrorCode.MQ_INVALID_ENVELOPE,
                    "Invalid MQ posting payload",
                    e);
        }
    }
}
