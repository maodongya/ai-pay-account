package com.payment.account.domain.repository; // 仓储接口包

import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import java.time.LocalDate; // 日期类型
import java.util.List; // 列表类型

public interface LedgerEntryRepository extends CrudRepository<LedgerEntryEntity> { // 总账分录仓储接口
    List<LedgerEntryEntity> findByVoucherNo(String tenantId, String voucherNo); // 按凭证号查总账分录

    List<LedgerEntryEntity> findByAccountingDate(String tenantId, LocalDate accountingDate, String currency); // 按会计日查总账分录
} // 方法体/类结束
