package com.payment.account.common.enums;

/**
 * Stable logical account types used by routing rules.
 */
public enum AccountType {
    PLATFORM_RESERVE(101),
    PLATFORM_FEE_INCOME(102),
    PLATFORM_MARKETING(103),
    MERCHANT_SETTLE(201),
    MERCHANT_FROZEN(202),
    MERCHANT_PAYABLE(203),
    USER_WALLET(301),
    USER_FROZEN(302),
    USER_POINTS(303);

    private final int code;

    AccountType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static AccountType fromCode(int code) {
        for (AccountType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown account type: " + code);
    }
}
