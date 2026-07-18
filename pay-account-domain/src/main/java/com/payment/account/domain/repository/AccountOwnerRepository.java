package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.AccountOwnerEntity; // 账户主体实体

import java.util.Optional; // 可选值容器

public interface AccountOwnerRepository { // 账户主体仓储接口

    AccountOwnerEntity save(AccountOwnerEntity entity); // 保存账户主体

    Optional<AccountOwnerEntity> findByOwner(Long ownerId, int ownerType); // 按主体 ID 与类型查询
}
