package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.AccountEntity; // 账户实体
import java.util.List; // 列表类型
import java.util.Optional; // 可选值类型

public interface AccountRepository extends CrudRepository<AccountEntity> { // 账户仓储接口
    Optional<AccountEntity> findByAccountNo(String tenantId, String accountNo); // 按租户+账户号查询账户

    List<AccountEntity> findByOwner(String tenantId, String ownerType, String ownerId, // 按主体维度查询账户列表
                                    String accountType, String currency); // 账户类型与币种（可选）
} // 方法体/类结束
