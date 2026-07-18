package com.payment.account.common.util; // 工具类所在包

import com.payment.account.common.enums.AccountType; // 账户类型枚举
import com.payment.account.common.enums.OwnerType; // 账户主体类型枚举

/**
 * 账户号生成器：{ownerType(2)}{accountType(3)}{ownerId(12)}{currency(3)}。
 */
public final class AccountNoGenerator {

    private AccountNoGenerator() { // 私有构造，禁止实例化
    }

    /**
     * 生成账户号
     *
     * @param ownerType   主体类型
     * @param accountType 账户类型
     * @param ownerId     主体 ID
     * @param currency    币种，为空时默认 CNY
     * @return 格式化后的账户号
     */
    public static String generate(OwnerType ownerType, AccountType accountType, long ownerId, String currency) {
        return String.format("%02d%03d%012d%s", // 按规则拼接各段
                ownerType.getCode(), // 主体类型编码（2 位）
                accountType.getCode(), // 账户类型编码（3 位）
                ownerId, // 主体 ID（12 位）
                currency == null ? "CNY" : currency); // 币种，默认人民币
    }
}
