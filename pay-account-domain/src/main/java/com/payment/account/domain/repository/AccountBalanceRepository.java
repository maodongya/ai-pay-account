package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.AccountBalanceEntity; // 账户余额实体

import java.math.BigDecimal; // 高精度金额类型
import java.util.Optional; // 可选值容器

public interface AccountBalanceRepository { // 账户余额仓储接口

    AccountBalanceEntity save(AccountBalanceEntity entity); // 保存账户余额

    Optional<AccountBalanceEntity> findByAccountNo(String accountNo); // 按账户号查询余额

    boolean updateCas(String accountNo, BigDecimal available, BigDecimal frozen, BigDecimal inTransit, int expectedVersion); // 乐观锁更新余额
}
