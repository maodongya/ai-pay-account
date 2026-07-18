package com.payment.account.common.enums; // 枚举类所在包

/**
 * 账户主体状态。
 */
public enum OwnerStatus {
    FROZEN(0), // 已冻结
    NORMAL(1), // 正常
    CLOSED(2); // 已关闭

    private final int code; // 状态编码

    OwnerStatus(int code) { // 枚举构造，绑定编码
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
