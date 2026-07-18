package com.payment.account.ledger.service.impl; // 总账服务实现类所在包

import com.payment.account.api.service.LedgerService; // 总账服务接口
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储
import org.springframework.stereotype.Service; // Spring 服务组件注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 业务日期类型

/**
 * 总账服务实现。
 */
@Service // 注册为 Spring 服务 Bean
public class LedgerServiceImpl implements LedgerService { // 总账服务实现类

    private final LedgerEntryRepository ledgerEntryRepository; // 总账分录仓储依赖

    public LedgerServiceImpl(LedgerEntryRepository ledgerEntryRepository) { // 构造注入仓储
        this.ledgerEntryRepository = ledgerEntryRepository; // 保存仓储引用
    }

    @Override // 实现接口方法
    public void syncToErp(LocalDate bizDate) { // 按业务日期同步至 ERP
        // Phase 3: batch push to ERP // 第三阶段批量推送 ERP
    }

    @Override // 实现接口方法
    public boolean isBalanced(LocalDate bizDate) { // 校验指定日期借贷是否平衡
        BigDecimal debit = ledgerEntryRepository.sumDebit(bizDate); // 汇总借方金额
        BigDecimal credit = ledgerEntryRepository.sumCredit(bizDate); // 汇总贷方金额
        return debit.compareTo(credit) == 0; // 比较借贷是否相等
    }
}
