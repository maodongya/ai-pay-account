package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.AccountOwnerEntity; // 账户主体实体
import java.util.Optional; // 可选值类型

public interface AccountOwnerRepository extends CrudRepository<AccountOwnerEntity> { // 账户主体仓储接口
    Optional<AccountOwnerEntity> findByOwnerKey(String tenantId, String ownerType, String ownerId); // 按主体键查账户主体
} // 方法体/类结束
