package com.payment.account.api.command; // 写操作上下文所在包

import com.payment.account.common.enums.BizType; // 业务类型枚举
import jakarta.validation.constraints.NotBlank; // 非空字符串校验
import jakarta.validation.constraints.NotNull; // 非空校验
import jakarta.validation.constraints.Size; // 长度校验

import java.io.Serializable; // 序列化标记接口
import java.time.Instant; // 业务发生时间

/**
 * The stable idempotency key is tenantId + bizNo + bizType. // 稳定幂等键为 tenantId + bizNo + bizType
 */
public record WriteContext( // 写请求公共上下文（幂等键组成部分）
        @NotBlank @Size(max = 64) String tenantId, // 租户 ID
        @NotBlank @Size(max = 64) String callerId, // 调用方 ID
        @NotBlank @Size(max = 64) String requestId, // 请求追踪 ID
        @NotBlank @Size(max = 128) String bizNo, // 业务单号
        @NotNull BizType bizType, // 业务类型
        @NotNull Instant occurredAt // 业务发生时间
) implements Serializable { // 可序列化 DTO
}
