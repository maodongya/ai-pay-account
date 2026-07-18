package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.payment.account.domain.entity.AccountEntryEntity; // 业务账分录实体
import com.payment.account.domain.mapper.AccountEntryMapper; // 业务账分录 Mapper
import com.payment.account.domain.repository.AccountEntryRepository; // 业务账分录仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.util.List; // 列表容器

@Repository // 注册为 Spring 仓储 Bean
public class AccountEntryRepositoryImpl implements AccountEntryRepository { // 业务账分录仓储实现

    private final AccountEntryMapper accountEntryMapper; // 业务账分录 Mapper

    public AccountEntryRepositoryImpl(AccountEntryMapper accountEntryMapper) { // 构造注入 Mapper
        this.accountEntryMapper = accountEntryMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public AccountEntryEntity save(AccountEntryEntity entity) { // 保存业务账分录
        return MapperHelper.save(accountEntryMapper, entity); // 调用通用插入并返回
    }

    @Override // 实现接口方法
    public List<AccountEntryEntity> listByTxnNo(String txnNo) { // 按事务号列出分录
        return accountEntryMapper.selectList(new QueryWrapper<AccountEntryEntity>().eq("txn_no", txnNo)); // 按事务号查询列表
    }

    @Override // 实现接口方法
    public List<AccountEntryEntity> listByAccountNo(String accountNo, int limit) { // 按账户号列出最近分录
        return accountEntryMapper.selectList(new QueryWrapper<AccountEntryEntity>() // 构造查询并取列表
                .eq("account_no", accountNo) // 匹配账户号
                .orderByDesc("create_time") // 按创建时间倒序
                .last("LIMIT " + limit)); // 限制返回条数
    }
}
