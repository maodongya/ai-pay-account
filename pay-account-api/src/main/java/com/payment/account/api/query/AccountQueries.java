package com.payment.account.api.query; // 账户查询对象所在包

import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举
import jakarta.validation.constraints.Max; // 最大值校验
import jakarta.validation.constraints.Min; // 最小值校验
import jakarta.validation.constraints.NotBlank; // 非空字符串校验
import jakarta.validation.constraints.NotNull; // 非空校验
import jakarta.validation.constraints.Size; // 长度校验

import java.io.Serializable; // 序列化标记接口
import java.time.Instant; // 时间点
import java.time.LocalDate; // 会计日期

public final class AccountQueries { // 账户读侧查询 DTO 容器
    private AccountQueries() { // 私有构造：禁止实例化
    }

    public record AccountsByOwnerQuery( // 按主体查账户列表
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotNull OwnerType ownerType, // 主体类型
            @NotBlank @Size(max = 64) String ownerId, // 主体 ID
            AccountType accountType, // 账户类型过滤（可选）
            @Size(min = 3, max = 3) String currency // 币种过滤（可选）
    ) implements Serializable { // 可序列化 DTO
    }

    public record BalanceQuery( // 余额查询
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotBlank @Size(max = 64) String accountNo, // 账号
            LocalDate accountingDate, // 会计日期（可选，默认当前会计日）
            @NotNull Consistency consistency // 一致性级别（强一致/最终一致）
    ) implements Serializable { // 可序列化 DTO
    }

    public record AccountEntriesQuery( // 子账流水分页查询
            @NotBlank @Size(max = 64) String tenantId, // 租户 ID
            @NotBlank @Size(max = 64) String accountNo, // 账号
            @NotNull Instant from, // 起始时间（含）
            @NotNull Instant to, // 结束时间（含）
            @Size(max = 256) String cursor, // 分页游标（可选）
            @Min(1) @Max(200) int limit // 每页条数（1–200）
    ) implements Serializable { // 可序列化 DTO
    }

    public enum Consistency { // 读一致性级别
        STRONG, // 强一致（读主库/最新快照）
        EVENTUAL // 最终一致（读从库/缓存）
    }
}
