package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.FreezeRecordEntity; // 冻结记录实体
import java.util.Optional; // 可选值类型

public interface FreezeRecordRepository extends CrudRepository<FreezeRecordEntity> { // 冻结记录仓储接口
    Optional<FreezeRecordEntity> findByFreezeNo(String tenantId, String freezeNo); // 按冻结单号查询
} // 方法体/类结束
