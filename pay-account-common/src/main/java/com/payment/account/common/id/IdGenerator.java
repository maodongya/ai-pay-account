package com.payment.account.common.id; // 分布式 ID 生成器接口所在包

public interface IdGenerator { // 全局唯一 ID 生成器契约
    long nextId(); // 生成下一个 64 位无符号长整型 ID

    default String nextStringId() { // 默认实现：将 ID 转为无符号十进制字符串
        return Long.toUnsignedString(nextId()); // 调用 nextId 并转为字符串
    }
}
