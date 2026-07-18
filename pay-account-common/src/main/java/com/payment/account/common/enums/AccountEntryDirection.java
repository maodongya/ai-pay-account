package com.payment.account.common.enums; // 枚举类所在包

/**
 * 业务账分录方向（对 available 的影响）。
 */
public enum AccountEntryDirection {
    IN(1), // 入账，增加可用余额
    OUT(2); // 出账，减少可用余额

    private final int code; // 方向编码

    AccountEntryDirection(int code) { // 枚举构造，绑定编码
        this.code = code; // 设置方向编码
    }

    /**
     * 获取方向编码
     *
     * @return 方向编码
     */
    public int getCode() {
        return code; // 返回方向编码
    }
}
