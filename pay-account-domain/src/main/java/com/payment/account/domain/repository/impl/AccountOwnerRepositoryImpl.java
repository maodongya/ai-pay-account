package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.AccountOwnerEntity; // 账户主体实体
import com.payment.account.domain.mapper.AccountOwnerMapper; // AccountOwner Mapper
import com.payment.account.domain.repository.AccountOwnerRepository; // 账户主体仓储接口

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.util.Optional; // 可选值类型

public class AccountOwnerRepositoryImpl extends AbstractMybatisRepository<AccountOwnerEntity> implements AccountOwnerRepository { // 账户主体仓储 MyBatis 实现
    private final AccountOwnerMapper typedMapper; // 强类型 Mapper
    public AccountOwnerRepositoryImpl(AccountOwnerMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override // 接口实现
    public Optional<AccountOwnerEntity> findByOwnerKey(String tenantId, String ownerType, String ownerId) { // 按主体键查账户主体
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountOwnerEntity>() // 包装查询结果为 Optional
                .eq(AccountOwnerEntity::getTenantId, tenantId) // 匹配租户 ID
                .eq(AccountOwnerEntity::getOwnerType, ownerType) // 匹配主体类型
                .eq(AccountOwnerEntity::getOwnerId, ownerId) // 匹配主体 ID
                .last("LIMIT 1"))); // 限制返回条数
    } // 方法体/类结束
} // 方法体/类结束
