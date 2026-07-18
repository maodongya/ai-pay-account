package com.payment.account.common.enums; // 枚举类所在包

/**
 * 总账借贷方向。
 */
public enum LedgerDirection {
    DEBIT(1), // 借方
    CREDIT(2); // 贷方

    private final int code; // 方向编码

    LedgerDirection(int code) { // 枚举构造，绑定编码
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
