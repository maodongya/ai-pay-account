package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.math.BigDecimal; // 金额类型
import java.time.LocalDate; // 日期类型

@TableName("account_balance") // 映射 account_balance 表
public class AccountBalanceEntity extends BaseEntity { // 账户余额实体
    private String accountNo; // 账户号
    private BigDecimal availableBalance; // 可用余额
    private BigDecimal frozenBalance; // 冻结余额
    private BigDecimal inTransitBalance; // 在途余额
    private BigDecimal previousDayBalance; // 上日余额
    private LocalDate lastTransactionDate; // 最后交易日期
    private LocalDate accountingDate; // 会计日
    private Long version; // 乐观锁版本号

    public String getAccountNo() { return accountNo; } // 获取AccountNo
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; } // 设置AccountNo
    public BigDecimal getAvailableBalance() { return availableBalance; } // 获取AvailableBalance
    public void setAvailableBalance(BigDecimal availableBalance) { this.availableBalance = availableBalance; } // 设置AvailableBalance
    public BigDecimal getFrozenBalance() { return frozenBalance; } // 获取FrozenBalance
    public void setFrozenBalance(BigDecimal frozenBalance) { this.frozenBalance = frozenBalance; } // 设置FrozenBalance
    public BigDecimal getInTransitBalance() { return inTransitBalance; } // 获取InTransitBalance
    public void setInTransitBalance(BigDecimal inTransitBalance) { this.inTransitBalance = inTransitBalance; } // 设置InTransitBalance
    public BigDecimal getPreviousDayBalance() { return previousDayBalance; } // 获取PreviousDayBalance
    public void setPreviousDayBalance(BigDecimal previousDayBalance) { this.previousDayBalance = previousDayBalance; } // 设置PreviousDayBalance
    public LocalDate getLastTransactionDate() { return lastTransactionDate; } // 获取LastTransactionDate
    public void setLastTransactionDate(LocalDate lastTransactionDate) { this.lastTransactionDate = lastTransactionDate; } // 设置LastTransactionDate
    public LocalDate getAccountingDate() { return accountingDate; } // 获取AccountingDate
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; } // 设置AccountingDate
    public Long getVersion() { return version; } // 获取Version
    public void setVersion(Long version) { this.version = version; } // 设置Version
} // 方法体/类结束
