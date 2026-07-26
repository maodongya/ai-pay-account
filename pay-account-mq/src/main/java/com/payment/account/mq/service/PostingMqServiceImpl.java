package com.payment.account.mq.service;

import com.payment.account.api.command.PostingCommands.MerchantDebitCommand;
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand;
import com.payment.account.api.command.PostingCommands.PayCommand;
import com.payment.account.api.command.PostingCommands.RechargeCommand;
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand;
import com.payment.account.api.command.WriteContext;
import com.payment.account.api.result.ApiResults.PostingResult;
import com.payment.account.common.enums.TxnStatus;
import com.payment.account.common.exception.AccountErrorCode;
import com.payment.account.common.exception.BizException;
import com.payment.account.core.service.impl.PostingServiceImpl;
import com.payment.account.domain.entity.InboxMessageEntity;
import com.payment.account.domain.repository.InboxMessageRepository;
import com.payment.account.mq.config.AccountMqProperties;
import com.payment.account.mq.converter.PostingMessageConverter;
import com.payment.account.mq.message.PostingCommandEnvelope;
import com.payment.account.mq.outbox.PostingResultOutboxWriter;
import com.payment.account.mq.AccountTopics;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostingMqServiceImpl implements PostingMqService {

    private static final String SCHEMA_VERSION = "1.0";
    private static final String STATUS_RECEIVED = "RECEIVED";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";

    private final PostingServiceImpl postingService;
    private final InboxMessageRepository inboxMessageRepository;
    private final PostingResultOutboxWriter postingResultOutboxWriter;
    private final AccountMqProperties properties;

    public PostingMqServiceImpl(PostingServiceImpl postingService,
                                  InboxMessageRepository inboxMessageRepository,
                                  PostingResultOutboxWriter postingResultOutboxWriter,
                                  AccountMqProperties properties) {
        this.postingService = postingService;
        this.inboxMessageRepository = inboxMessageRepository;
        this.postingResultOutboxWriter = postingResultOutboxWriter;
        this.properties = properties;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PostingResult accept(PostingCommandEnvelope envelope) {
        validateEnvelope(envelope);
        PostingMessageConverter.validateBizType(envelope);

        var existing = inboxMessageRepository.findByMessageId(
                envelope.context().tenantId(), envelope.messageId());
        if (existing.isPresent()) {
            return handleDuplicateInbox(existing.get(), envelope);
        }

        insertInbox(envelope);
        try {
            PostingResult result = dispatch(PostingMessageConverter.toCommand(envelope));
            postingResultOutboxWriter.write(envelope, result);
            inboxMessageRepository.markSuccess(
                    envelope.context().tenantId(),
                    envelope.messageId(),
                    result.transactionNo());
            return result;
        } catch (BizException e) {
            inboxMessageRepository.markFailed(
                    envelope.context().tenantId(),
                    envelope.messageId(),
                    e.getCode() + ": " + e.getMessage());
            throw e;
        }
    }

    private PostingResult handleDuplicateInbox(InboxMessageEntity existing, PostingCommandEnvelope envelope) {
        if (STATUS_SUCCESS.equals(existing.getStatus())) {
            return successPlaceholder(envelope.context());
        }
        if (STATUS_FAILED.equals(existing.getStatus())) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE,
                    "Duplicate failed messageId: " + envelope.messageId());
        }
        throw new BizException(AccountErrorCode.SERVICE_BUSY, "Message is still being processed");
    }

    private PostingResult successPlaceholder(WriteContext context) {
        return new PostingResult(
                context.requestId(),
                null,
                context.bizNo(),
                context.bizType(),
                TxnStatus.SUCCEEDED,
                true,
                null,
                null,
                null,
                null,
                false,
                context.occurredAt());
    }

    private void insertInbox(PostingCommandEnvelope envelope) {
        WriteContext context = envelope.context();
        InboxMessageEntity entity = new InboxMessageEntity();
        entity.setTenantId(context.tenantId());
        entity.setMessageId(envelope.messageId());
        entity.setTopic(AccountTopics.POSTING_COMMAND);
        entity.setTag(envelope.commandType().name());
        entity.setBusinessKey(PostingResultOutboxWriter.businessKey(context));
        entity.setPayloadDigest(digest(envelope));
        entity.setStatus(STATUS_RECEIVED);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        inboxMessageRepository.save(entity);
    }

    private PostingResult dispatch(Object command) {
        if (command instanceof MerchantSettleCommand settleCommand) {
            return postingService.settleMerchant(settleCommand);
        }
        if (command instanceof MerchantDebitCommand debitCommand) {
            return postingService.debitMerchantSettlement(debitCommand);
        }
        if (command instanceof RechargeCommand rechargeCommand) {
            return postingService.recharge(rechargeCommand);
        }
        if (command instanceof PayCommand payCommand) {
            return postingService.pay(payCommand);
        }
        if (command instanceof UnifiedPostingCommand unifiedCommand) {
            return postingService.post(unifiedCommand);
        }
        throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE, "Unsupported command payload");
    }

    private void validateEnvelope(PostingCommandEnvelope envelope) {
        if (envelope == null
                || envelope.messageId() == null
                || envelope.messageId().isBlank()
                || envelope.commandType() == null
                || envelope.context() == null) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE, "Envelope is incomplete");
        }
        if (!SCHEMA_VERSION.equals(envelope.schemaVersion())) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE,
                    "Unsupported schemaVersion: " + envelope.schemaVersion());
        }
        if (properties.isRejectSyncOnlyOnMq() && !envelope.commandType().mqAllowed()) {
            throw new BizException(AccountErrorCode.MQ_SYNC_ONLY_REJECTED,
                    "Command type must use Dubbo sync channel");
        }
        if (!properties.getCallerWhitelist().contains(envelope.context().callerId())) {
            throw new BizException(AccountErrorCode.MQ_CALLER_NOT_ALLOWED,
                    "Caller not allowed: " + envelope.context().callerId());
        }
    }

    private static String digest(PostingCommandEnvelope envelope) {
        String raw = envelope.messageId()
                + "|" + envelope.commandType()
                + "|" + envelope.context().tenantId()
                + "|" + envelope.context().bizNo()
                + "|" + envelope.context().bizType();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
