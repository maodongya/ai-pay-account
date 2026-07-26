package com.payment.account.common.exception; // 账务错误码枚举所在包

public enum AccountErrorCode { // 账务系统标准错误码
    INVALID_ARGUMENT("ACC-4000", false, "Invalid request"), // 非法请求参数
    INVALID_AMOUNT("ACC-4001", false, "Invalid amount"), // 非法金额
    INVALID_CURRENCY("ACC-4002", false, "Invalid currency"), // 非法币种
    IDEMPOTENCY_CONFLICT("ACC-4003", false, "Idempotency key was reused with different content"), // 幂等键复用但内容不一致
    ACCOUNT_NOT_FOUND("ACC-4040", false, "Account not found"), // 账户不存在
    TRANSACTION_NOT_FOUND("ACC-4041", false, "Transaction not found"), // 交易不存在
    ACCOUNT_STATUS_NOT_ALLOWED("ACC-4090", false, "Account status does not allow this operation"), // 账户状态不允许该操作
    INSUFFICIENT_BALANCE("ACC-4091", false, "Insufficient balance"), // 余额不足
    FREEZE_AMOUNT_EXCEEDED("ACC-4092", false, "Requested amount exceeds remaining frozen amount"), // 请求金额超过剩余冻结额
    POSTING_RULE_NOT_FOUND("ACC-4220", false, "Posting rule not found"), // 过账规则未找到
    MQ_SYNC_ONLY_REJECTED("ACC-4221", false, "Sync-only posting command rejected on MQ channel"),
    MQ_CALLER_NOT_ALLOWED("ACC-4222", false, "MQ caller is not allowed"),
    MQ_INVALID_ENVELOPE("ACC-4223", false, "Invalid MQ posting envelope"),
    UNBALANCED_POSTING("ACC-5001", false, "Posting is not balanced"), // 借贷不平衡
    CONCURRENT_UPDATE("ACC-5030", true, "Concurrent account update"), // 并发更新冲突（可重试）
    SERVICE_BUSY("ACC-5031", true, "Account service is temporarily busy"), // 服务繁忙（可重试）
    RESULT_UNKNOWN("ACC-5200", true, "Posting result is unknown"), // 过账结果未知（可查询/重试）
    INTERNAL_ERROR("ACC-5000", false, "Internal account error"); // 内部错误

    private final String code; // 对外错误码字符串
    private final boolean retryable; // 是否建议客户端重试
    private final String defaultMessage; // 默认英文错误消息

    AccountErrorCode(String code, boolean retryable, String defaultMessage) { // 构造：绑定码、重试标记、默认消息
        this.code = code; // 赋值错误码
        this.retryable = retryable; // 赋值重试标记
        this.defaultMessage = defaultMessage; // 赋值默认消息
    }

    public String getCode() { // 获取错误码字符串
        return code; // 返回 code
    }

    public boolean isRetryable() { // 是否可重试
        return retryable; // 返回重试标记
    }

    public String getDefaultMessage() { // 获取默认错误消息
        return defaultMessage; // 返回默认消息
    }
}
