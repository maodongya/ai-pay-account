package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.AccountEntryEntity; // 业务账分录实体

import java.util.List; // 列表容器

public interface AccountEntryRepository { // 业务账分录仓储接口

    AccountEntryEntity save(AccountEntryEntity entity); // 保存业务账分录

    List<AccountEntryEntity> listByTxnNo(String txnNo); // 按事务号列出分录

    List<AccountEntryEntity> listByAccountNo(String accountNo, int limit); // 按账户号列出最近分录
}
