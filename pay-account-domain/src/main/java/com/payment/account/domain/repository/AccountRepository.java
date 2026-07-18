package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.AccountEntity; // 逻辑账户实体

import java.util.List; // 列表容器
import java.util.Optional; // 可选值容器

public interface AccountRepository { // 逻辑账户仓储接口

    AccountEntity save(AccountEntity entity); // 保存账户

    Optional<AccountEntity> findByAccountNo(String accountNo); // 按账户号查询

    Optional<AccountEntity> findByOwnerAndType(int ownerType, Long ownerId, int accountType, String currency); // 按主体与账户类型查询

    List<AccountEntity> listByOwner(int ownerType, Long ownerId); // 按主体列出全部账户
}
