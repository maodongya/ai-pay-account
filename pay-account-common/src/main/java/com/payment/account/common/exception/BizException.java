package com.payment.account.common.exception; // 异常类所在包

/**
 * 业务异常，携带统一错误码。
 */
public class BizException extends RuntimeException {

    private final AccountErrorCode errorCode; // 关联的业务错误码

    /**
     * 使用错误码构造业务异常
     *
     * @param errorCode 错误码枚举
     */
    public BizException(AccountErrorCode errorCode) {
        super(errorCode.getMessage()); // 以错误码默认消息作为异常信息
        this.errorCode = errorCode; // 保存错误码引用
    }

    /**
     * 使用错误码及附加详情构造业务异常
     *
     * @param errorCode 错误码枚举
     * @param detail    附加详情
     */
    public BizException(AccountErrorCode errorCode, String detail) {
        super(errorCode.getMessage() + ": " + detail); // 拼接默认消息与详情
        this.errorCode = errorCode; // 保存错误码引用
    }

    /**
     * 获取关联的错误码
     *
     * @return 错误码枚举
     */
    public AccountErrorCode getErrorCode() {
        return errorCode; // 返回错误码
    }
}
