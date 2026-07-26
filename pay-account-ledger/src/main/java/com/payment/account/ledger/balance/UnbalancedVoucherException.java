package com.payment.account.ledger.balance; // 凭证平衡校验异常所在包
public final class UnbalancedVoucherException extends IllegalArgumentException { // 凭证借贷不平衡时抛出的非法参数异常
    public UnbalancedVoucherException(String message) { super(message); } // 构造异常并传入错误信息
}
