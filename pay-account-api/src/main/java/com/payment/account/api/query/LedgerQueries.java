package com.payment.account.api.query; // 总账查询对象所在包

import com.payment.account.common.enums.BizType; // 业务类型枚举
import jakarta.validation.constraints.NotBlank; // 非空字符串校验
import jakarta.validation.constraints.NotNull; // 非空校验
import jakarta.validation.constraints.Size; // 长度校验

import java.io.Serializable; // 序列化标记接口
import java.time.LocalDate; // 会计日期

public final class LedgerQueries { // 总账相关查询 DTO 容器
    private LedgerQueries() { // 私有构造：禁止实例化
    }

    public record VoucherQuery( // 按凭证号查询
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotBlank @Size(max = 64) String voucherNo // 凭证号
    ) implements Serializable { // 可序列化 DTO
    }

    public record TrialBalanceQuery( // 试算平衡查询
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotNull LocalDate accountingDate, // 会计日期
            @Size(min = 3, max = 3) String currency // 币种（可选，3 位 ISO）
    ) implements Serializable { // 可序列化 DTO
    }

    public record PostingByIdempotencyKeyQuery( // 按幂等键查询过账结果
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotBlank @Size(max = 128) String bizNo, // 业务单号
            @NotNull BizType bizType // 业务类型
    ) implements Serializable { // 可序列化 DTO
    }

    public record PostingByTransactionNoQuery( // 按交易号查询过账结果
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotBlank @Size(max = 64) String transactionNo // 交易号
    ) implements Serializable { // 可序列化 DTO
    }
}
