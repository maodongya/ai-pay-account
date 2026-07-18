package com.payment.account.domain.repository; // 领域仓储接口所在包

import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 日期类型，用于业务日期
import java.util.List; // 列表容器

public interface LedgerEntryRepository { // 总账分录仓储接口

    void saveBatch(List<LedgerEntryEntity> entries); // 批量保存总账分录

    List<LedgerEntryEntity> listByTxnNo(String txnNo); // 按事务号列出总账分录

    BigDecimal sumDebit(LocalDate bizDate); // 汇总指定日期借方金额

    BigDecimal sumCredit(LocalDate bizDate); // 汇总指定日期贷方金额
}
