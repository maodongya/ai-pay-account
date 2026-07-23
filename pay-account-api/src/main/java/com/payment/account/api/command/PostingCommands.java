package com.payment.account.api.command;

import com.payment.account.common.enums.PostingEventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public final class PostingCommands {
    private PostingCommands() {
    }

    public record RechargeCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String userId,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record PayCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String userId,
            @NotBlank @Size(max = 64) String merchantId,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record RefundCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 128) String originalPayBizNo,
            @NotBlank @Size(max = 64) String userId,
            @NotBlank @Size(max = 64) String merchantId,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record MerchantSettleCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String merchantId,
            @Valid @NotNull Amount settlementAmount,
            @Valid @NotNull NonNegativeAmount platformFee,
            @Size(max = 128) String settlementBatchNo
    ) implements Serializable {
    }

    public record MerchantFreezeCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String merchantId,
            @NotBlank @Size(max = 128) String freezeBizNo,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record MerchantUnfreezeCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String merchantId,
            @NotBlank @Size(max = 128) String freezeBizNo,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record MerchantDeductCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String merchantId,
            @NotBlank @Size(max = 128) String freezeBizNo,
            @Valid @NotNull Amount amount
    ) implements Serializable {
    }

    public record MerchantDebitCommand(
            @Valid @NotNull WriteContext context,
            @NotBlank @Size(max = 64) String merchantId,
            @Valid @NotNull Amount amount,
            @Size(max = 256) String reason
    ) implements Serializable {
    }

    public record UnifiedPostingCommand(
            @Valid @NotNull WriteContext context,
            @NotNull PostingEventType eventType,
            @NotBlank @Size(max = 64) String subjectId,
            @Size(max = 64) String counterpartySubjectId,
            @Valid @NotNull Amount amount,
            @NotNull LocalDate accountingDate,
            @Size(max = 64) String productCode,
            @Size(max = 64) String channelCode,
            Map<String, String> dimensions
    ) implements Serializable {
        public UnifiedPostingCommand {
            dimensions = dimensions == null ? Map.of() : Map.copyOf(dimensions);
        }
    }

    public record Amount(
            @NotNull @DecimalMin(value = "0", inclusive = false)
            @Digits(integer = 16, fraction = 4) BigDecimal value,
            @NotBlank @Size(min = 3, max = 3) String currency
    ) implements Serializable {
    }

    public record NonNegativeAmount(
            @NotNull @DecimalMin("0") @Digits(integer = 16, fraction = 4) BigDecimal value,
            @NotBlank @Size(min = 3, max = 3) String currency
    ) implements Serializable {
    }
}
