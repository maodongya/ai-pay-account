package com.payment.account.common.enums;

public enum OwnerType {
    PLATFORM(1),
    MERCHANT(2),
    USER(3),
    AGENT(4),
    PARTNER(5);

    private final int code;

    OwnerType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static OwnerType fromCode(int code) {
        for (OwnerType value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unknown owner type: " + code);
    }
}
