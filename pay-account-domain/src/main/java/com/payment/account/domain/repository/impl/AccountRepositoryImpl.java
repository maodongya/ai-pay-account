package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.payment.account.domain.entity.AccountEntity; // 逻辑账户实体
import com.payment.account.domain.mapper.AccountMapper; // 逻辑账户 Mapper
import com.payment.account.domain.repository.AccountRepository; // 逻辑账户仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.util.List; // 列表容器
import java.util.Optional; // 可选值容器

@Repository // 注册为 Spring 仓储 Bean
public class AccountRepositoryImpl implements AccountRepository { // 逻辑账户仓储实现

    private final AccountMapper accountMapper; // 逻辑账户 Mapper

    public AccountRepositoryImpl(AccountMapper accountMapper) { // 构造注入 Mapper
        this.accountMapper = accountMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public AccountEntity save(AccountEntity entity) { // 保存账户
        return MapperHelper.save(accountMapper, entity); // 调用通用插入并返回
    }

    @Override // 实现接口方法
    public Optional<AccountEntity> findByAccountNo(String accountNo) { // 按账户号查询
        return Optional.ofNullable(accountMapper.selectById(accountNo)); // 按主键查询并包装为 Optional
    }

    @Override // 实现接口方法
    public Optional<AccountEntity> findByOwnerAndType(int ownerType, Long ownerId, int accountType, String currency) { // 按主体与账户类型查询
        return Optional.ofNullable(accountMapper.selectOne(new QueryWrapper<AccountEntity>() // 构造查询并取单条
                .eq("owner_type", ownerType) // 匹配主体类型
                .eq("owner_id", ownerId) // 匹配主体 ID
                .eq("account_type", accountType) // 匹配账户类型
                .eq("currency", currency))); // 匹配币种
    }

    @Override // 实现接口方法
    public List<AccountEntity> listByOwner(int ownerType, Long ownerId) { // 按主体列出全部账户
        return accountMapper.selectList(new QueryWrapper<AccountEntity>() // 构造查询并取列表
                .eq("owner_type", ownerType) // 匹配主体类型
                .eq("owner_id", ownerId)); // 匹配主体 ID
    }
}
