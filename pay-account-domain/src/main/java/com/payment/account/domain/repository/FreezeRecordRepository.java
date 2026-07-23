package com.payment.account.domain.repository;

import com.payment.account.domain.entity.FreezeRecordEntity;
import java.util.Optional;

public interface FreezeRecordRepository extends CrudRepository<FreezeRecordEntity> {
    Optional<FreezeRecordEntity> findByFreezeNo(String tenantId, String freezeNo);
}
