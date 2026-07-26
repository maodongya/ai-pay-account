package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.AccountBalanceEntity; // 余额实体
import java.util.Optional; // 可选值类型
import java.math.BigDecimal; // 金额类型
import java.time.LocalDate; // 日期类型

public interface AccountBalanceRepository extends CrudRepository<AccountBalanceEntity> { // 余额仓储接口
    Optional<AccountBalanceEntity> findByAccountNo(String tenantId, String accountNo); // 按租户+账户号查询账户
    boolean compareAndSet(String tenantId, String accountNo, long expectedVersion, // CAS 乐观锁更新余额
                          BigDecimal availableBalance, BigDecimal frozenBalance, // 新可用/冻结余额
                          BigDecimal inTransitBalance, BigDecimal minimumAvailableBalance, // 新在途余额与可用下限
                          LocalDate lastTransactionDate, LocalDate accountingDate); // 最后交易日期与会计日
} // 方法体/类结束
