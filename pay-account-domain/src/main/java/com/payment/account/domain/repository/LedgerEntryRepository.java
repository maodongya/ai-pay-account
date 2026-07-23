package com.payment.account.domain.repository;

import com.payment.account.domain.entity.LedgerEntryEntity;
import java.util.List;

public interface LedgerEntryRepository extends CrudRepository<LedgerEntryEntity> {
    List<LedgerEntryEntity> findByVoucherNo(String tenantId, String voucherNo);
}
