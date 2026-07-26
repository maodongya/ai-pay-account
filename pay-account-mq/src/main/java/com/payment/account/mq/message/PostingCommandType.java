package com.payment.account.mq.message;

import com.payment.account.common.enums.BizType;

public enum PostingCommandType {
    SETTLE_CREDIT(BizType.SETTLE_CREDIT, true),
    SETTLE_DEBIT(BizType.SETTLE_DEBIT, true),
    FEE_INCOME(BizType.FEE_INCOME, true),
    CLEARANCE_POST(BizType.SETTLE_CREDIT, true),
    UNIFIED_POST(null, true),
    RECHARGE(BizType.RECHARGE, true),
    PAY(BizType.PAY, true),
    REFUND(BizType.REFUND, true),
    SETTLE_FREEZE(BizType.SETTLE_FREEZE, false),
    SETTLE_DEDUCT(BizType.SETTLE_DEDUCT, false),
    SETTLE_UNFREEZE(BizType.SETTLE_UNFREEZE, false);

    private final BizType defaultBizType;
    private final boolean mqAllowed;

    PostingCommandType(BizType defaultBizType, boolean mqAllowed) {
        this.defaultBizType = defaultBizType;
        this.mqAllowed = mqAllowed;
    }

    public BizType defaultBizType() {
        return defaultBizType;
    }

    public boolean mqAllowed() {
        return mqAllowed;
    }
}
