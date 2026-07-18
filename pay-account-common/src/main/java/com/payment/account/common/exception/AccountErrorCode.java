package com.payment.account.common.exception; // 异常类所在包

/**
 * 账户账务系统统一错误码。
 */
public enum AccountErrorCode {
    SUCCESS(0, "success"), // 成功
    ACCOUNT_NOT_FOUND(10001, "account not found"), // 账户不存在
    INSUFFICIENT_BALANCE(10002, "insufficient balance"), // 余额不足
    OWNER_FROZEN(10003, "owner frozen"), // 主体已冻结
    OWNER_CLOSED(10004, "owner closed"), // 主体已关闭
    DUPLICATE_TXN(11001, "duplicate transaction"), // 重复事务
    LEDGER_UNBALANCED(11002, "ledger entries unbalanced"), // 总账借贷不平衡
    CONCURRENT_UPDATE(11003, "concurrent balance update conflict"), // 并发更新冲突
    INVALID_PARAM(11004, "invalid parameter"), // 参数非法
    SUBJECT_NOT_FOUND(13001, "subject not found"), // 科目不存在
    ERP_SYNC_FAILED(13002, "erp sync failed"); // ERP 同步失败

    private final int code; // 错误码数值
    private final String message; // 错误描述消息

    AccountErrorCode(int code, String message) { // 枚举构造，绑定码值与消息
        this.code = code; // 设置错误码
        this.message = message; // 设置错误消息
    }

    /**
     * 获取错误码数值
     *
     * @return 错误码
     */
    public int getCode() {
        return code; // 返回错误码
    }

    /**
     * 获取错误描述消息
     *
     * @return 错误消息
     */
    public String getMessage() {
        return message; // 返回错误消息
    }
}
