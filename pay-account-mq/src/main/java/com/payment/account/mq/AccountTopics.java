package com.payment.account.mq;

public final class AccountTopics {

    public static final String POSTING_COMMAND = "account-posting-command";
    public static final String POSTING_RESULT = "account-posting-result";
    public static final String LEDGER_SYNC = "account-ledger-sync";
    public static final String RECONCILIATION = "account-reconciliation";

    private AccountTopics() {
    }
}
