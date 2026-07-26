package com.payment.account.common.enums; // 账户状态枚举所在包

/**
 * Account status and its default debit/credit permissions. // 账户状态及其默认借贷权限
 */
public enum AccountStatus { // 账户生命周期状态
    INITIALIZING(false, false), // 初始化中：不可借不可贷
    ACTIVE(true, true), // 正常：可借可贷
    CREDIT_ONLY(true, false), // 仅贷：可入账不可出账
    DEBIT_ONLY(false, true), // 仅借：可出账不可入账
    FROZEN(false, false), // 冻结：不可借不可贷
    CLOSED(false, false); // 已关闭：不可借不可贷

    private final boolean creditAllowed; // 是否允许贷方（入账）
    private final boolean debitAllowed; // 是否允许借方（出账）

    AccountStatus(boolean creditAllowed, boolean debitAllowed) { // 构造：绑定借贷权限
        this.creditAllowed = creditAllowed; // 赋值贷方权限
        this.debitAllowed = debitAllowed; // 赋值借方权限
    }

    public boolean isCreditAllowed() { // 是否允许贷方操作
        return creditAllowed; // 返回贷方权限
    }

    public boolean isDebitAllowed() { // 是否允许借方操作
        return debitAllowed; // 返回借方权限
    }
}
