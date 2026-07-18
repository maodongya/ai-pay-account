package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.MerchantPayableSuspendEntity; // 商户应付挂账实体

import java.util.Optional; // 可选值容器

public interface MerchantPayableSuspendRepository { // 商户应付挂账仓储接口

    MerchantPayableSuspendEntity save(MerchantPayableSuspendEntity entity); // 保存挂账记录

    Optional<MerchantPayableSuspendEntity> findByBizNo(String bizNo); // 按业务单号查询挂账
}
