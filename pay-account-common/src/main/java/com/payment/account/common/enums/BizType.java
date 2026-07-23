package com.payment.account.common.enums;

/**
 * Business type is part of the immutable idempotency key: tenantId + bizNo + bizType.
 */
public enum BizType {
    ACCOUNT_OPEN(0),
    RECHARGE(1),
    PAY(2),
    REFUND(3),
    WITHDRAW(4),
    SETTLE_CREDIT(5),
    SETTLE_FREEZE(6),
    SETTLE_DEDUCT(7),
    SETTLE_UNFREEZE(8),
    TRANSFER(9),
    ADJUST(10),
    MARKETING(11),
    FEE_INCOME(12),
    SETTLE_DEBIT(13);

    private final int code;

    BizType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static BizType fromCode(int code) {
        for (BizType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown business type: " + code);
    }
}
