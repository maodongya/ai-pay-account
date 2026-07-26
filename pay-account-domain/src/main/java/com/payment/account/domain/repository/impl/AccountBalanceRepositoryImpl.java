package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.AccountBalanceEntity; // 余额实体
import com.payment.account.domain.mapper.AccountBalanceMapper; // 余额 Mapper
import com.payment.account.domain.repository.AccountBalanceRepository; // 余额仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.math.BigDecimal; // 金额
import java.time.LocalDate; // 日期
import java.util.Optional; // 可选值

public class AccountBalanceRepositoryImpl extends AbstractMybatisRepository<AccountBalanceEntity> implements AccountBalanceRepository { // 余额仓储 MyBatis 实现
    private final AccountBalanceMapper typedMapper; // 强类型 Mapper
    public AccountBalanceRepositoryImpl(AccountBalanceMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：父类 + 保存 typedMapper

    @Override public Optional<AccountBalanceEntity> findByAccountNo(String tenantId, String accountNo) { // 按租户+账户号查余额
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<AccountBalanceEntity>() // 单条查询
            .eq(AccountBalanceEntity::getTenantId, tenantId).eq(AccountBalanceEntity::getAccountNo, accountNo).last("LIMIT 1"))); // 租户+账号匹配，限制 1 条
    } // 方法体/类结束
    @Override public boolean compareAndSet(String tenantId, String accountNo, long expectedVersion, // CAS 更新余额
            BigDecimal availableBalance, BigDecimal frozenBalance, BigDecimal inTransitBalance, // 新余额三桶
            BigDecimal minimumAvailableBalance, LocalDate lastTransactionDate, LocalDate accountingDate) { // 约束与日期
        return typedMapper.updateBalancesCas(tenantId, accountNo, expectedVersion, availableBalance, // 调用 Mapper CAS SQL
            frozenBalance, inTransitBalance, minimumAvailableBalance, lastTransactionDate, accountingDate) == 1; // 影响 1 行表示成功
    } // 方法体/类结束
} // 方法体/类结束
