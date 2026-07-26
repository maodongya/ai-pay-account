package com.payment.account.common.exception; // 业务异常类所在包

import java.util.Objects; // 对象工具（非空校验）

public class BizException extends RuntimeException { // 账务领域业务异常（携带标准错误码）
    private final AccountErrorCode errorCode; // 关联的账务错误码

    public BizException(AccountErrorCode errorCode) { // 构造：仅错误码，使用默认消息
        this(errorCode, errorCode.getDefaultMessage(), null); // 委托三参构造，无 cause
    }

    public BizException(AccountErrorCode errorCode, String message) { // 构造：错误码 + 自定义消息
        this(errorCode, message, null); // 委托三参构造，无 cause
    }

    public BizException(AccountErrorCode errorCode, String message, Throwable cause) { // 构造：完整信息
        super(message, cause); // 设置异常消息与根因
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode"); // 错误码不可为空
    }

    public AccountErrorCode getErrorCode() { // 获取关联错误码枚举
        return errorCode; // 返回错误码
    }

    public String getCode() { // 获取对外暴露的错误码字符串
        return errorCode.getCode(); // 如 ACC-4091
    }

    public boolean isRetryable() { // 判断该异常是否建议客户端重试
        return errorCode.isRetryable(); // 委托错误码的重试标记
    }
}
