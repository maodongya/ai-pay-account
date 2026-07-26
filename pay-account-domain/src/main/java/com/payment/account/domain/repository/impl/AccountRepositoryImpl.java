package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.AccountEntity; // 账户实体
import com.payment.account.domain.mapper.AccountMapper; // Account Mapper
import com.payment.account.domain.repository.AccountRepository; // 账户仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.util.List; // 列表类型
import java.util.Optional; // 可选值类型

public class AccountRepositoryImpl extends AbstractMybatisRepository<AccountEntity> implements AccountRepository { // 账户仓储 MyBatis 实现
    private final AccountMapper typedMapper; // 强类型 Mapper
    public AccountRepositoryImpl(AccountMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override public Optional<AccountEntity> findByAccountNo(String tenantId, String accountNo) { // 按租户+账户号查询账户
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountEntity>() // 包装查询结果为 Optional
            .eq(AccountEntity::getTenantId, tenantId).eq(AccountEntity::getAccountNo, accountNo).last("LIMIT 1"))); // 匹配租户 ID
    } // 方法体/类结束

    @Override // 接口实现
    public List<AccountEntity> findByOwner(String tenantId, String ownerType, String ownerId, // 按主体维度查询账户列表
                                           String accountType, String currency) { // 账户类型与币种参数
        LambdaQueryWrapper<AccountEntity> wrapper = new LambdaQueryWrapper<AccountEntity>() // 构建查询条件
                .eq(AccountEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(AccountEntity::getOwnerType, ownerType) // 匹配主体类型
                .eq(AccountEntity::getOwnerId, ownerId); // 匹配主体 ID
        if (accountType != null) { // 账户类型可选过滤
            wrapper.eq(AccountEntity::getAccountType, accountType); // 匹配账户类型
        } // 方法体/类结束
        if (currency != null) { // 币种可选过滤
            wrapper.eq(AccountEntity::getCurrency, currency); // 匹配币种
        } // 方法体/类结束
        return typedMapper.selectList(wrapper); // 执行查询并返回
    } // 方法体/类结束
} // 方法体/类结束
