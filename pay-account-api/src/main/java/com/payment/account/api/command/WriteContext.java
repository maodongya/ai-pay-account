package com.payment.account.api.command;

import com.payment.account.common.enums.BizType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.Instant;

/**
 * The stable idempotency key is tenantId + bizNo + bizType.
 */
public record WriteContext(
        @NotBlank @Size(max = 64) String tenantId,
        @NotBlank @Size(max = 64) String callerId,
        @NotBlank @Size(max = 64) String requestId,
        @NotBlank @Size(max = 128) String bizNo,
        @NotNull BizType bizType,
        @NotNull Instant occurredAt
) implements Serializable {
}
