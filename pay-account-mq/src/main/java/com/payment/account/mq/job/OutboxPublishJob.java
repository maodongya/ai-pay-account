package com.payment.account.mq.job;

import com.payment.account.domain.entity.OutboxEventEntity;
import com.payment.account.domain.repository.OutboxEventRepository;
import com.payment.account.mq.AccountTopics;
import com.payment.account.mq.config.AccountMqProperties;
import java.util.List;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "pay.account.mq", name = "enabled", havingValue = "true")
public class OutboxPublishJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublishJob.class);

    private final OutboxEventRepository outboxEventRepository;
    private final RocketMQTemplate rocketMQTemplate;
    private final AccountMqProperties properties;

    public OutboxPublishJob(OutboxEventRepository outboxEventRepository,
                            RocketMQTemplate rocketMQTemplate,
                            AccountMqProperties properties) {
        this.outboxEventRepository = outboxEventRepository;
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${pay.account.mq.outbox-scan-interval-ms:1000}")
    public void publishPendingResults() {
        List<OutboxEventEntity> pending = outboxEventRepository.findPending(
                properties.getDefaultTenantId(),
                AccountTopics.POSTING_RESULT,
                properties.getOutboxBatchSize());
        for (OutboxEventEntity event : pending) {
            publishOne(event);
        }
    }

    private void publishOne(OutboxEventEntity event) {
        String destination = event.getTopic();
        if (event.getTag() != null && !event.getTag().isBlank()) {
            destination = event.getTopic() + ":" + event.getTag();
        }
        try {
            rocketMQTemplate.syncSend(destination,
                    MessageBuilder.withPayload(event.getPayload()).build());
            outboxEventRepository.markSent(event.getTenantId(), event.getEventId());
        } catch (Exception e) {
            log.warn("Failed to publish outbox eventId={} topic={}", event.getEventId(), event.getTopic(), e);
            outboxEventRepository.markFailed(event.getTenantId(), event.getEventId(), e.getMessage());
        }
    }
}
