package com.payment.account.common.id;

public interface IdGenerator {
    long nextId();

    default String nextStringId() {
        return Long.toUnsignedString(nextId());
    }
}
