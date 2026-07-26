package com.payment.account.api.command; // 账户命令 DTO 所在包

import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举
import jakarta.validation.Valid; // 嵌套对象校验
import jakarta.validation.constraints.NotBlank; // 非空字符串校验
import jakarta.validation.constraints.NotNull; // 非空校验
import jakarta.validation.constraints.Size; // 长度校验

import java.io.Serializable; // 序列化标记接口

public final class AccountCommands { // 账户相关命令 DTO 容器（不可实例化）
    private AccountCommands() { // 私有构造：禁止实例化
    }

    public record OpenAccountCommand( // 开户命令
            @Valid @NotNull WriteContext context, // 写上下文（幂等键等）
            @NotNull OwnerType ownerType, // 主体类型
            @NotBlank @Size(max = 64) String ownerId, // 主体 ID
            @NotNull AccountType accountType, // 逻辑账户类型
            @NotBlank @Size(min = 3, max = 3) String currency, // 币种（3 位 ISO）
            @Size(max = 64) String businessDimension, // 业务维度（可选）
            @Size(max = 64) String subAccountDimension // 子账户维度（可选）
    ) implements Serializable { // 可序列化 DTO
    }
}
