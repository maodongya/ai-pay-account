package com.payment.account.mq; // MQ 主题常量所在包

public final class AccountTopics { // 账务相关 MQ Topic 名称常量

    public static final String POSTING_COMMAND = "account-posting-command"; // 过账命令 Topic
    public static final String POSTING_RESULT = "account-posting-result"; // 过账结果 Topic
    public static final String LEDGER_SYNC = "account-ledger-sync"; // 总账同步 Topic
    public static final String RECONCILIATION = "account-reconciliation"; // 对账 Topic

    private AccountTopics() { // 私有构造，禁止实例化
    }
}
