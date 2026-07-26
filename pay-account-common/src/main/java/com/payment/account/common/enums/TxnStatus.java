package com.payment.account.common.enums; // 交易状态枚举所在包

/**
 * Public transaction status. INIT is always exposed as PROCESSING, never as failure. // 对外交易状态；INIT 始终映射为 PROCESSING，不暴露为失败
 */
public enum TxnStatus { // 过账交易对外状态
    PROCESSING(false), // 处理中（非终态）
    SUCCEEDED(true), // 成功（终态）
    FAILED(true), // 失败（终态）
    UNKNOWN(false); // 结果未知（非终态，可查询恢复）

    private final boolean terminal; // 是否为终态

    TxnStatus(boolean terminal) { // 构造：绑定是否终态
        this.terminal = terminal; // 赋值终态标记
    }

    public boolean isTerminal() { // 判断是否为终态
        return terminal; // 返回终态标记
    }
}
