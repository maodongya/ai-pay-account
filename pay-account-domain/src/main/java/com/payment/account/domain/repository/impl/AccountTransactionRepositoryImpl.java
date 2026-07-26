package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.AccountTransactionEntity; // 交易头实体
import com.payment.account.domain.mapper.AccountTransactionMapper; // AccountTransaction Mapper
import com.payment.account.domain.repository.AccountTransactionRepository; // 交易仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.util.Optional; // 可选值类型

public class AccountTransactionRepositoryImpl extends AbstractMybatisRepository<AccountTransactionEntity> implements AccountTransactionRepository { // 交易仓储 MyBatis 实现
    private final AccountTransactionMapper typedMapper; // 强类型 Mapper
    public AccountTransactionRepositoryImpl(AccountTransactionMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override public Optional<AccountTransactionEntity> findByBusinessKey(String tenantId, String bizNo, String bizType) { // 按业务键查交易（幂等）
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountTransactionEntity>() // 包装查询结果为 Optional
            .eq(AccountTransactionEntity::getTenantId, tenantId).eq(AccountTransactionEntity::getBizNo, bizNo) // 匹配租户 ID
            .eq(AccountTransactionEntity::getBizType, bizType).last("LIMIT 1"))); // 匹配业务类型
    } // 方法体/类结束

    @Override // 接口实现
    public Optional<AccountTransactionEntity> findByTransactionNo(String tenantId, String transactionNo) { // 按交易号查分录/交易
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountTransactionEntity>() // 包装查询结果为 Optional
                .eq(AccountTransactionEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(AccountTransactionEntity::getTransactionNo, transactionNo) // 匹配交易号
                .last("LIMIT 1"))); // 限制返回条数
    } // 方法体/类结束
} // 方法体/类结束
