package com.payment.account.common.enums; // 枚举类所在包

/**
 * 账务业务类型。
 */
public enum BizType {
    RECHARGE(1), // 充值
    PAY(2), // 支付
    REFUND(3), // 退款
    WITHDRAW(4), // 提现
    SETTLE_CREDIT(5), // 结算入账
    SETTLE_FREEZE(6), // 结算冻结
    SETTLE_DEDUCT(7), // 结算扣减
    SETTLE_UNFREEZE(8), // 结算解冻
    TRANSFER(9), // 转账
    ADJUST(10), // 调账
    MARKETING(11), // 营销
    FEE_INCOME(12); // 手续费收入

    private final int code; // 业务类型编码

    BizType(int code) { // 枚举构造，绑定编码
        this.code = code; // 设置类型编码
    }

    /**
     * 获取业务类型编码
     *
     * @return 类型编码
     */
    public int getCode() {
        return code; // 返回类型编码
    }

    /**
     * 根据编码解析业务类型
     *
     * @param code 类型编码
     * @return 对应的业务类型枚举
     */
    public static BizType fromCode(int code) {
        for (BizType type : values()) { // 遍历所有枚举值
            if (type.code == code) { // 匹配编码
                return type; // 返回匹配的枚举
            }
        }
        throw new IllegalArgumentException("Unknown BizType code: " + code); // 未知编码则抛异常
    }
}
