package com.payment.account.common.enums; // 业务类型枚举所在包

/**
 * Business type is part of the immutable idempotency key: tenantId + bizNo + bizType. // 业务类型是幂等键 tenantId+bizNo+bizType 的组成部分
 */
public enum BizType { // 账务业务类型（与幂等键绑定）
    ACCOUNT_OPEN(0), // 开户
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
    FEE_INCOME(12), // 手续费收入
    SETTLE_DEBIT(13); // 结算出账

    private final int code; // 持久化/传输用整型编码

    BizType(int code) { // 枚举构造：绑定编码
        this.code = code; // 赋值业务类型编码
    }

    public int getCode() { // 获取整型编码
        return code; // 返回 code
    }

    public static BizType fromCode(int code) { // 按编码反查枚举
        for (BizType value : values()) { // 遍历所有枚举值
            if (value.code == code) { // 编码匹配
                return value; // 返回对应枚举
            }
        }
        throw new IllegalArgumentException("Unknown business type: " + code); // 未知编码抛异常
    }
}
