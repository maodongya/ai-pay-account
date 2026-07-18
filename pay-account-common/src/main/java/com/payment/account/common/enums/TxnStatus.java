package com.payment.account.common.enums; // 枚举类所在包

/**
 * 账务事务状态。
 */
public enum TxnStatus {
    INIT(0), // 初始态
    SUCCESS(1), // 成功
    FAILED(2); // 失败

    private final int code; // 状态编码

    TxnStatus(int code) { // 枚举构造，绑定编码
        this.code = code; // 设置状态编码
    }

    /**
     * 获取状态编码
     *
     * @return 状态编码
     */
    public int getCode() {
        return code; // 返回状态编码
    }
}
