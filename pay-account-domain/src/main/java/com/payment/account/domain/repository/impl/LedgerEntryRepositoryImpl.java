package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import com.payment.account.domain.mapper.LedgerEntryMapper; // LedgerEntry Mapper
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.time.LocalDate; // 日期类型
import java.util.List; // 列表类型

public class LedgerEntryRepositoryImpl extends AbstractMybatisRepository<LedgerEntryEntity> implements LedgerEntryRepository { // 总账分录仓储 MyBatis 实现
    private final LedgerEntryMapper typedMapper; // 强类型 Mapper
    public LedgerEntryRepositoryImpl(LedgerEntryMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override public List<LedgerEntryEntity> findByVoucherNo(String tenantId, String voucherNo) { // 按凭证号查总账分录
        return typedMapper.selectList(new LambdaQueryWrapper<LedgerEntryEntity>() // 执行查询并返回
            .eq(LedgerEntryEntity::getTenantId, tenantId).eq(LedgerEntryEntity::getVoucherNo, voucherNo) // 匹配租户 ID
            .orderByAsc(LedgerEntryEntity::getEntrySeq)); // 按分录序号升序
    } // 方法体/类结束

    @Override // 接口实现
    public List<LedgerEntryEntity> findByAccountingDate(String tenantId, LocalDate accountingDate, String currency) { // 按会计日查总账分录
        LambdaQueryWrapper<LedgerEntryEntity> wrapper = new LambdaQueryWrapper<LedgerEntryEntity>() // 构建查询条件
                .eq(LedgerEntryEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(LedgerEntryEntity::getAccountingDate, accountingDate); // 匹配会计日
        if (currency != null) { // 币种可选过滤
            wrapper.eq(LedgerEntryEntity::getCurrency, currency); // 匹配币种
        } // 方法体/类结束
        return typedMapper.selectList(wrapper); // 执行查询并返回
    } // 方法体/类结束
} // 方法体/类结束
