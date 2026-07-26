package com.payment.account.api.command; // 过账命令 DTO 所在包

import com.payment.account.common.enums.PostingEventType; // 过账事件类型枚举
import jakarta.validation.Valid; // 嵌套对象校验
import jakarta.validation.constraints.DecimalMin; // 最小值校验
import jakarta.validation.constraints.Digits; // 整数/小数位数校验
import jakarta.validation.constraints.NotBlank; // 非空字符串校验
import jakarta.validation.constraints.NotNull; // 非空校验
import jakarta.validation.constraints.Size; // 长度校验

import java.io.Serializable; // 序列化标记接口
import java.math.BigDecimal; // 高精度金额
import java.time.LocalDate; // 会计日期
import java.util.Map; // 扩展维度键值对

public final class PostingCommands { // 过账写命令 DTO 容器
    private PostingCommands() { // 私有构造：禁止实例化
    }

    public record RechargeCommand( // 用户充值命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String userId, // 用户 ID
            @Valid @NotNull Amount amount // 充值金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record PayCommand( // 用户支付命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String userId, // 用户 ID
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @Valid @NotNull Amount amount // 支付金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record RefundCommand( // 退款命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 128) String originalPayBizNo, // 原支付业务单号
            @NotBlank @Size(max = 64) String userId, // 用户 ID
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @Valid @NotNull Amount amount // 退款金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record MerchantSettleCommand( // 商户结算命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @Valid @NotNull Amount settlementAmount, // 结算金额
            @Valid @NotNull NonNegativeAmount platformFee, // 平台手续费（非负）
            @Size(max = 128) String settlementBatchNo // 结算批次号（可选）
    ) implements Serializable { // 可序列化 DTO
    }

    public record MerchantFreezeCommand( // 商户资金冻结命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @NotBlank @Size(max = 128) String freezeBizNo, // 冻结业务单号
            @Valid @NotNull Amount amount // 冻结金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record MerchantUnfreezeCommand( // 商户资金解冻命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @NotBlank @Size(max = 128) String freezeBizNo, // 原冻结业务单号
            @Valid @NotNull Amount amount // 解冻金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record MerchantDeductCommand( // 商户冻结资金扣减命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @NotBlank @Size(max = 128) String freezeBizNo, // 原冻结业务单号
            @Valid @NotNull Amount amount // 扣减金额
    ) implements Serializable { // 可序列化 DTO
    }

    public record MerchantDebitCommand( // 商户结算户扣款命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotBlank @Size(max = 64) String merchantId, // 商户 ID
            @Valid @NotNull Amount amount, // 扣款金额
            @Size(max = 256) String reason // 扣款原因（可选）
    ) implements Serializable { // 可序列化 DTO
    }

    public record UnifiedPostingCommand( // 统一事件驱动过账命令
            @Valid @NotNull WriteContext context, // 写上下文
            @NotNull PostingEventType eventType, // 过账事件类型
            @NotBlank @Size(max = 64) String subjectId, // 主体 ID（借/贷一方）
            @Size(max = 64) String counterpartySubjectId, // 对手方主体 ID（可选）
            @Valid @NotNull Amount amount, // 过账金额
            @NotNull LocalDate accountingDate, // 会计日期
            @Size(max = 64) String productCode, // 产品码（可选）
            @Size(max = 64) String channelCode, // 渠道码（可选）
            Map<String, String> dimensions // 扩展维度（可选）
    ) implements Serializable { // 可序列化 DTO
        public UnifiedPostingCommand { // 紧凑构造器：规范化 dimensions
            dimensions = dimensions == null ? Map.of() : Map.copyOf(dimensions); // 空则空 Map，否则不可变拷贝
        }
    }

    public record Amount( // 正数金额（必须大于 0）
            @NotNull @DecimalMin(value = "0", inclusive = false) // 必须大于 0
            @Digits(integer = 16, fraction = 4) BigDecimal value, // 金额数值（最多 16 整数 + 4 小数）
            @NotBlank @Size(min = 3, max = 3) String currency // 币种（3 位 ISO）
    ) implements Serializable { // 可序列化 DTO
    }

    public record NonNegativeAmount( // 非负金额（可为 0）
            @NotNull @DecimalMin("0") @Digits(integer = 16, fraction = 4) BigDecimal value, // 金额数值（非负）
            @NotBlank @Size(min = 3, max = 3) String currency // 币种（3 位 ISO）
    ) implements Serializable { // 可序列化 DTO
    }
}
