package com.payment.account.common.enums; // 枚举类所在包

/**
 * 逻辑账户类型。
 */
public enum AccountType {
    PLATFORM_RESERVE(101), // 平台备付金账户
    PLATFORM_FEE_INCOME(102), // 平台手续费收入账户
    PLATFORM_MARKETING(103), // 平台营销账户
    MERCHANT_SETTLE(201), // 商户结算账户
    MERCHANT_FROZEN(202), // 商户冻结账户
    MERCHANT_PAYABLE(203), // 商户应付账户
    USER_WALLET(301), // 用户钱包账户
    USER_FROZEN(302), // 用户冻结账户
    USER_POINTS(303); // 用户积分账户

    private final int code; // 账户类型编码

    AccountType(int code) { // 枚举构造，绑定编码
        this.code = code; // 设置类型编码
    }

    /**
     * 获取账户类型编码
     *
     * @return 类型编码
     */
    public int getCode() {
        return code; // 返回类型编码
    }

    /**
     * 根据编码解析账户类型
     *
     * @param code 类型编码
     * @return 对应的账户类型枚举
     */
    public static AccountType fromCode(int code) {
        for (AccountType type : values()) { // 遍历所有枚举值
            if (type.code == code) { // 匹配编码
                return type; // 返回匹配的枚举
            }
        }
        throw new IllegalArgumentException("Unknown AccountType code: " + code); // 未知编码则抛异常
    }
}
