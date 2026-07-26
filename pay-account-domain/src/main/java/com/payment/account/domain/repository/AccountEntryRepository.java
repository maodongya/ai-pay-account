package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.AccountEntryEntity; // 子账分录实体
import java.time.Instant; // 时间戳类型
import java.util.List; // 列表类型

public interface AccountEntryRepository extends CrudRepository<AccountEntryEntity> { // 子账分录仓储接口
    List<AccountEntryEntity> findByAccountNo(String tenantId, String accountNo, Instant from, Instant to, int limit); // 按账户号+时间范围查分录

    List<AccountEntryEntity> findByTransactionNo(String tenantId, String transactionNo); // 按交易号查分录/交易
} // 方法体/类结束
