package com.payment.account.ledger.rule; // 科目映射规则所在包

public interface SubjectMapping { // 账户类型到会计科目的映射接口
    String subjectFor(String accountType); // 根据账户类型返回对应科目编码
}
