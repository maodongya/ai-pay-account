package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.AccountTransactionEntity; // 账务事务实体

import java.util.Optional; // 可选值容器

public interface AccountTransactionRepository { // 账务事务仓储接口

    AccountTransactionEntity save(AccountTransactionEntity entity); // 保存账务事务

    boolean existsByBizNoAndType(String bizNo, int bizType); // 判断业务单号与类型是否已存在

    Optional<AccountTransactionEntity> findByBizNoAndType(String bizNo, int bizType); // 按业务单号与类型查询

    void markSuccess(String txnNo); // 标记事务成功
}
