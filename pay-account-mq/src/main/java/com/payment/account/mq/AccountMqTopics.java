package com.payment.account.mq; // MQ 相关类所在包

/**
 * MQ Topic 常量。
 */
public final class AccountMqTopics {

    public static final String ACCOUNT_CREDIT = "account_credit_topic"; // 账户入账 Topic
    public static final String ACCOUNT_DEBIT = "account_debit_topic"; // 账户出账 Topic
    public static final String ACCOUNT_SETTLE_OP = "account_settle_op_topic"; // 结算操作 Topic
    public static final String ACCOUNT_LEDGER_SYNC = "account_ledger_sync_topic"; // 总账同步 Topic

    private AccountMqTopics() { // 私有构造，禁止实例化
    }
}
