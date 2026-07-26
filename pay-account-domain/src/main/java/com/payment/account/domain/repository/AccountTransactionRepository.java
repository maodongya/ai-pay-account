package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.AccountTransactionEntity; // 交易头实体
import java.util.Optional; // 可选值类型

public interface AccountTransactionRepository extends CrudRepository<AccountTransactionEntity> { // 交易仓储接口
    Optional<AccountTransactionEntity> findByBusinessKey(String tenantId, String bizNo, String bizType); // 按业务键查交易（幂等）

    Optional<AccountTransactionEntity> findByTransactionNo(String tenantId, String transactionNo); // 按交易号查分录/交易
} // 方法体/类结束
