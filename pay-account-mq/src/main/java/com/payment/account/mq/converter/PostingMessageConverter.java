package com.payment.account.mq.converter;

import com.payment.account.api.command.PostingCommands;
import com.payment.account.api.command.PostingCommands.Amount;
import com.payment.account.api.command.PostingCommands.MerchantDebitCommand;
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand;
import com.payment.account.api.command.PostingCommands.NonNegativeAmount;
import com.payment.account.api.command.PostingCommands.PayCommand;
import com.payment.account.api.command.PostingCommands.RechargeCommand;
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand;
import com.payment.account.api.command.WriteContext;
import com.payment.account.common.enums.PostingEventType;
import com.payment.account.common.exception.AccountErrorCode;
import com.payment.account.common.exception.BizException;
import com.payment.account.mq.message.PostingCommandEnvelope;
import com.payment.account.mq.message.PostingCommandType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class PostingMessageConverter {

    private PostingMessageConverter() {
    }

    public static Object toCommand(PostingCommandEnvelope envelope) {
        if (!envelope.commandType().mqAllowed()) {
            throw new BizException(AccountErrorCode.MQ_SYNC_ONLY_REJECTED,
                    "Command type " + envelope.commandType() + " must use Dubbo sync channel");
        }
        return switch (envelope.commandType()) {
            case SETTLE_CREDIT -> toMerchantSettle(envelope);
            case SETTLE_DEBIT -> toMerchantDebit(envelope);
            case RECHARGE -> toRecharge(envelope);
            case PAY -> toPay(envelope);
            case UNIFIED_POST -> toUnifiedPost(envelope);
            case CLEARANCE_POST -> throw new BizException(AccountErrorCode.POSTING_RULE_NOT_FOUND,
                    "CLEARANCE_POST not implemented yet");
            case FEE_INCOME, REFUND -> throw new BizException(AccountErrorCode.POSTING_RULE_NOT_FOUND,
                    envelope.commandType() + " not implemented yet");
            default -> throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE,
                    "Unsupported commandType: " + envelope.commandType());
        };
    }

    private static MerchantSettleCommand toMerchantSettle(PostingCommandEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        String merchantId = requiredString(payload, "merchantId");
        BigDecimal settlementAmount = resolveSettlementAmount(payload);
        BigDecimal platformFee = optionalDecimal(payload, "platformFee", BigDecimal.ZERO);
        String batchNo = optionalString(payload, "settlementBatchNo");
        if (batchNo == null) {
            batchNo = optionalString(payload, "batchNo");
        }
        return new MerchantSettleCommand(
                envelope.context(),
                merchantId,
                amount(settlementAmount, payload),
                nonNegativeAmount(platformFee, payload),
                batchNo);
    }

    private static MerchantDebitCommand toMerchantDebit(PostingCommandEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new MerchantDebitCommand(
                envelope.context(),
                requiredString(payload, "merchantId"),
                amount(requiredDecimal(payload, "amount"), payload),
                optionalString(payload, "reason"));
    }

    private static RechargeCommand toRecharge(PostingCommandEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new RechargeCommand(
                envelope.context(),
                requiredString(payload, "userId"),
                amount(requiredDecimal(payload, "amount"), payload));
    }

    private static PayCommand toPay(PostingCommandEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new PayCommand(
                envelope.context(),
                requiredString(payload, "userId"),
                requiredString(payload, "merchantId"),
                amount(requiredDecimal(payload, "amount"), payload));
    }

    private static UnifiedPostingCommand toUnifiedPost(PostingCommandEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        PostingEventType eventType = PostingEventType.valueOf(requiredString(payload, "eventType"));
        LocalDate accountingDate = LocalDate.parse(requiredString(payload, "accountingDate"));
        @SuppressWarnings("unchecked")
        Map<String, String> dimensions = payload.get("dimensions") instanceof Map<?, ?> map
                ? (Map<String, String>) map
                : Map.of();
        return new UnifiedPostingCommand(
                envelope.context(),
                eventType,
                requiredString(payload, "subjectId"),
                optionalString(payload, "counterpartySubjectId"),
                amount(requiredDecimal(payload, "amount"), payload),
                accountingDate,
                optionalString(payload, "productCode"),
                optionalString(payload, "channelCode"),
                dimensions);
    }

    private static BigDecimal resolveSettlementAmount(Map<String, Object> payload) {
        if (payload.containsKey("settlementAmount")) {
            return requiredDecimal(payload, "settlementAmount");
        }
        if (payload.containsKey("merchantIncome")) {
            return requiredDecimal(payload, "merchantIncome");
        }
        throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE,
                "settlementAmount or merchantIncome is required");
    }

    private static Amount amount(BigDecimal value, Map<String, Object> payload) {
        return new Amount(value, currency(payload));
    }

    private static NonNegativeAmount nonNegativeAmount(BigDecimal value, Map<String, Object> payload) {
        return new NonNegativeAmount(value, currency(payload));
    }

    private static String currency(Map<String, Object> payload) {
        String direct = optionalString(payload, "currency");
        if (direct != null) {
            return direct;
        }
        Object amountNode = payload.get("amount");
        if (amountNode instanceof Map<?, ?> map) {
            Object currency = map.get("currency");
            if (currency != null) {
                return currency.toString();
            }
        }
        Object settlementAmount = payload.get("settlementAmount");
        if (settlementAmount instanceof Map<?, ?> map) {
            Object currency = map.get("currency");
            if (currency != null) {
                return currency.toString();
            }
        }
        return "CNY";
    }

    private static String requiredString(Map<String, Object> payload, String key) {
        String value = optionalString(payload, key);
        if (value == null || value.isBlank()) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE, "Missing field: " + key);
        }
        return value;
    }

    private static String optionalString(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        return value == null ? null : value.toString();
    }

    private static BigDecimal requiredDecimal(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE, "Missing field: " + key);
        }
        return toDecimal(value);
    }

    private static BigDecimal optionalDecimal(Map<String, Object> payload, String key, BigDecimal defaultValue) {
        Object value = payload.get(key);
        return value == null ? defaultValue : toDecimal(value);
    }

    private static BigDecimal toDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof Map<?, ?> map) {
            Object inner = map.get("value");
            if (inner == null) {
                throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE, "Missing amount.value");
            }
            return new BigDecimal(inner.toString());
        }
        return new BigDecimal(value.toString());
    }

    public static void validateBizType(PostingCommandEnvelope envelope) {
        PostingCommandType commandType = envelope.commandType();
        if (commandType.defaultBizType() == null) {
            return;
        }
        WriteContext context = envelope.context();
        if (context.bizType() != commandType.defaultBizType()) {
            throw new BizException(AccountErrorCode.MQ_INVALID_ENVELOPE,
                    "context.bizType " + context.bizType() + " mismatches commandType " + commandType);
        }
    }
}
