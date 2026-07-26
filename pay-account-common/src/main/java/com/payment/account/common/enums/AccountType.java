package com.payment.account.common.enums; // 账户类型枚举所在包

/**
 * Stable logical account types used by routing rules. // 路由规则使用的稳定逻辑账户类型
 */
public enum AccountType { // 逻辑账户类型（用于开户与路由）
    PLATFORM_RESERVE(101), // 平台备付金
    PLATFORM_FEE_INCOME(102), // 平台手续费收入
    PLATFORM_MARKETING(103), // 平台营销账户
    MERCHANT_SETTLE(201), // 商户结算户
    MERCHANT_FROZEN(202), // 商户冻结户
    MERCHANT_PAYABLE(203), // 商户应付户
    USER_WALLET(301), // 用户钱包
    USER_FROZEN(302), // 用户冻结户
    USER_POINTS(303); // 用户积分户

    private final int code; // 持久化/账号生成用整型编码

    AccountType(int code) { // 枚举构造：绑定编码
        this.code = code; // 赋值账户类型编码
    }

    public int getCode() { // 获取整型编码
        return code; // 返回 code
    }

    public static AccountType fromCode(int code) { // 按编码反查枚举
        for (AccountType value : values()) { // 遍历所有枚举值
            if (value.code == code) { // 编码匹配
                return value; // 返回对应枚举
            }
        }
        throw new IllegalArgumentException("Unknown account type: " + code); // 未知编码抛异常
    }
}
