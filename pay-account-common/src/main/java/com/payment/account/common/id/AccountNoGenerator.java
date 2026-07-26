package com.payment.account.common.id; // 账号生成器所在包

import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 主体类型枚举

import java.util.Objects; // 对象工具（非空校验）

public final class AccountNoGenerator { // 按主体与账户类型生成账号
    private final IdGenerator idGenerator; // 底层分布式 ID 生成器

    public AccountNoGenerator(IdGenerator idGenerator) { // 构造注入 ID 生成器
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator"); // 非空校验并赋值
    }

    public String next(OwnerType ownerType, AccountType accountType) { // 生成下一个账号
        Objects.requireNonNull(ownerType, "ownerType"); // 主体类型不可为空
        Objects.requireNonNull(accountType, "accountType"); // 账户类型不可为空
        return "%02d%03d%s".formatted( // 格式：2 位主体码 + 3 位账户类型码 + 雪花 ID 字符串
                ownerType.getCode(), // 主体类型编码
                accountType.getCode(), // 账户类型编码
                idGenerator.nextStringId()); // 无符号 ID 字符串
    }
}
