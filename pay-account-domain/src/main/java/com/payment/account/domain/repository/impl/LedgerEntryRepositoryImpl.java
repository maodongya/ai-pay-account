package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import com.payment.account.domain.mapper.LedgerEntryMapper; // 总账分录 Mapper
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储接口
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 日期类型，用于业务日期
import java.util.List; // 列表容器

@Repository // 注册为 Spring 仓储 Bean
public class LedgerEntryRepositoryImpl implements LedgerEntryRepository { // 总账分录仓储实现

    private final LedgerEntryMapper ledgerEntryMapper; // 总账分录 Mapper

    public LedgerEntryRepositoryImpl(LedgerEntryMapper ledgerEntryMapper) { // 构造注入 Mapper
        this.ledgerEntryMapper = ledgerEntryMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public void saveBatch(List<LedgerEntryEntity> entries) { // 批量保存总账分录
        for (LedgerEntryEntity entry : entries) { // 遍历待保存分录
            ledgerEntryMapper.insert(entry); // 逐条插入
        }
    }

    @Override // 实现接口方法
    public List<LedgerEntryEntity> listByTxnNo(String txnNo) { // 按事务号列出总账分录
        return ledgerEntryMapper.selectList(new QueryWrapper<LedgerEntryEntity>().eq("txn_no", txnNo)); // 按事务号查询列表
    }

    @Override // 实现接口方法
    public BigDecimal sumDebit(LocalDate bizDate) { // 汇总指定日期借方金额
        return ledgerEntryMapper.sumByDateAndDirection(bizDate, 1); // 方向 1 表示借方
    }

    @Override // 实现接口方法
    public BigDecimal sumCredit(LocalDate bizDate) { // 汇总指定日期贷方金额
        return ledgerEntryMapper.sumByDateAndDirection(bizDate, 2); // 方向 2 表示贷方
    }
}
