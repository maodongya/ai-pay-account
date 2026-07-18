package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper; // MyBatis-Plus 更新条件构造器
import com.payment.account.domain.entity.AccountBalanceEntity; // 账户余额实体
import com.payment.account.domain.mapper.AccountBalanceMapper; // 账户余额 Mapper
import com.payment.account.domain.repository.AccountBalanceRepository; // 账户余额仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 日期时间类型，用于记录更新时间
import java.util.Optional; // 可选值容器

@Repository // 注册为 Spring 仓储 Bean
public class AccountBalanceRepositoryImpl implements AccountBalanceRepository { // 账户余额仓储实现

    private final AccountBalanceMapper accountBalanceMapper; // 账户余额 Mapper

    public AccountBalanceRepositoryImpl(AccountBalanceMapper accountBalanceMapper) { // 构造注入 Mapper
        this.accountBalanceMapper = accountBalanceMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public AccountBalanceEntity save(AccountBalanceEntity entity) { // 保存账户余额
        return MapperHelper.save(accountBalanceMapper, entity); // 调用通用插入并返回
    }

    @Override // 实现接口方法
    public Optional<AccountBalanceEntity> findByAccountNo(String accountNo) { // 按账户号查询余额
        return Optional.ofNullable(accountBalanceMapper.selectById(accountNo)); // 按主键查询并包装为 Optional
    }

    @Override // 实现接口方法
    public boolean updateCas(String accountNo, BigDecimal available, BigDecimal frozen, BigDecimal inTransit,
                             int expectedVersion) { // 乐观锁更新余额
        AccountBalanceEntity update = new AccountBalanceEntity(); // 构造更新对象
        update.available = available; // 设置可用余额
        update.frozen = frozen; // 设置冻结余额
        update.inTransit = inTransit; // 设置在途余额
        update.updateTime = LocalDateTime.now(); // 设置当前更新时间
        return accountBalanceMapper.update(update, new UpdateWrapper<AccountBalanceEntity>() // 执行条件更新
                .eq("account_no", accountNo) // 匹配账户号
                .eq("version", expectedVersion) // 匹配期望版本号
                .setSql("version = version + 1")) > 0; // 版本号自增并判断是否更新成功
    }
}
