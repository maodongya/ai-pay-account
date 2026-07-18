package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper; // MyBatis-Plus 更新条件构造器
import com.payment.account.domain.entity.AccountOwnerEntity; // 账户主体实体
import com.payment.account.domain.mapper.AccountOwnerMapper; // 账户主体 Mapper
import com.payment.account.domain.repository.AccountOwnerRepository; // 账户主体仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.util.Optional; // 可选值容器

@Repository // 注册为 Spring 仓储 Bean
public class AccountOwnerRepositoryImpl implements AccountOwnerRepository { // 账户主体仓储实现

    private final AccountOwnerMapper accountOwnerMapper; // 账户主体 Mapper

    public AccountOwnerRepositoryImpl(AccountOwnerMapper accountOwnerMapper) { // 构造注入 Mapper
        this.accountOwnerMapper = accountOwnerMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public AccountOwnerEntity save(AccountOwnerEntity entity) { // 保存账户主体
        AccountOwnerEntity existing = accountOwnerMapper.selectOne(new QueryWrapper<AccountOwnerEntity>() // 查询是否已存在
                .eq("owner_id", entity.ownerId) // 匹配主体 ID
                .eq("owner_type", entity.ownerType)); // 匹配主体类型
        if (existing == null) { // 不存在则新增
            return MapperHelper.save(accountOwnerMapper, entity); // 调用通用插入并返回
        }
        accountOwnerMapper.update(entity, new UpdateWrapper<AccountOwnerEntity>() // 已存在则更新
                .eq("owner_id", entity.ownerId) // 匹配主体 ID
                .eq("owner_type", entity.ownerType)); // 匹配主体类型
        return entity; // 返回已保存实体
    }

    @Override // 实现接口方法
    public Optional<AccountOwnerEntity> findByOwner(Long ownerId, int ownerType) { // 按主体 ID 与类型查询
        return Optional.ofNullable(accountOwnerMapper.selectOne(new QueryWrapper<AccountOwnerEntity>() // 构造查询并取单条
                .eq("owner_id", ownerId) // 匹配主体 ID
                .eq("owner_type", ownerType))); // 匹配主体类型
    }
}
