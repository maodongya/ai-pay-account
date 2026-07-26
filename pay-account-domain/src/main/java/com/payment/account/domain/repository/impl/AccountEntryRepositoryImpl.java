package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.AccountEntryEntity; // 子账分录实体
import com.payment.account.domain.mapper.AccountEntryMapper; // AccountEntry Mapper
import com.payment.account.domain.repository.AccountEntryRepository; // 子账分录仓储接口

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.time.Instant; // 时间戳类型
import java.time.LocalDateTime; // 日期时间类型
import java.time.ZoneOffset; // 时区偏移
import java.util.List; // 列表类型

public class AccountEntryRepositoryImpl extends AbstractMybatisRepository<AccountEntryEntity> implements AccountEntryRepository { // 子账分录仓储 MyBatis 实现
    private final AccountEntryMapper typedMapper; // 强类型 Mapper
    public AccountEntryRepositoryImpl(AccountEntryMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override // 接口实现
    public List<AccountEntryEntity> findByAccountNo(String tenantId, String accountNo, Instant from, Instant to, // 按账户号+时间范围查分录
                                                    int limit) { // 最大返回条数
        LocalDateTime fromTime = LocalDateTime.ofInstant(from, ZoneOffset.UTC); // 起始 Instant 转 LocalDateTime（UTC）
        LocalDateTime toTime = LocalDateTime.ofInstant(to, ZoneOffset.UTC); // 结束 Instant 转 LocalDateTime（UTC）
        return typedMapper.selectList(new LambdaQueryWrapper<AccountEntryEntity>() // 执行查询并返回
                .eq(AccountEntryEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(AccountEntryEntity::getAccountNo, accountNo) // 匹配账户号
                .ge(AccountEntryEntity::getPostedAt, fromTime) // 起始时间（含）
                .le(AccountEntryEntity::getPostedAt, toTime) // 结束时间（含）
                .orderByDesc(AccountEntryEntity::getPostedAt) // 按过账时间降序
                .last("LIMIT " + Math.max(1, Math.min(limit, 200)))); // 限制返回条数
    } // 方法体/类结束

    @Override // 接口实现
    public List<AccountEntryEntity> findByTransactionNo(String tenantId, String transactionNo) { // 按交易号查分录/交易
        return typedMapper.selectList(new LambdaQueryWrapper<AccountEntryEntity>() // 执行查询并返回
                .eq(AccountEntryEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(AccountEntryEntity::getTransactionNo, transactionNo) // 匹配交易号
                .orderByAsc(AccountEntryEntity::getEntrySeq)); // 按分录序号升序
    } // 方法体/类结束
} // 方法体/类结束
