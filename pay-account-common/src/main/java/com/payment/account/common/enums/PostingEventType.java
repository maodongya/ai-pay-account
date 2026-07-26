package com.payment.account.common.enums; // 过账事件类型枚举所在包

public enum PostingEventType { // 统一过账事件类型
    ACCOUNT_OPENED, // 开户完成
    RECHARGE_SUCCEEDED, // 充值成功
    PAYMENT_SUCCEEDED, // 支付成功
    REFUND_SUCCEEDED, // 退款成功
    SETTLEMENT_CREDITED, // 结算入账
    FUNDS_FROZEN, // 资金冻结
    FUNDS_UNFROZEN, // 资金解冻
    FROZEN_FUNDS_DEDUCTED, // 冻结资金扣减
    SETTLEMENT_DEBITED, // 结算出账
    REVERSAL // 冲正/撤销
}
