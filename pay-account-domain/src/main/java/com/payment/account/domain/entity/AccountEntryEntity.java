package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.math.BigDecimal; // 金额类型
import java.time.LocalDate; // 日期类型
import java.time.LocalDateTime; // 日期时间类型

@TableName("account_entry") // 映射 account_entry 表
public class AccountEntryEntity extends BaseEntity { // 子账分录实体
    private String entryId; // 分录 ID
    private String transactionNo; // 交易号
    private Integer entrySeq; // 分录序号
    private String accountNo; // 账户号
    private String counterpartyAccountNo; // 对手方账户号
    private String direction; // 方向（借/贷）
    private String balanceComponent; // 余额桶（可用/冻结/在途）
    private BigDecimal amount; // 金额
    private BigDecimal balanceBefore; // 变动前余额
    private BigDecimal balanceAfter; // 变动后余额
    private LocalDate accountingDate; // 会计日
    private LocalDateTime postedAt; // 过账时间
    private Long ruleVersion; // 规则版本号

    public String getEntryId() { return entryId; } // 获取EntryId
    public void setEntryId(String entryId) { this.entryId = entryId; } // 设置EntryId
    public String getTransactionNo() { return transactionNo; } // 获取TransactionNo
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; } // 设置TransactionNo
    public Integer getEntrySeq() { return entrySeq; } // 获取EntrySeq
    public void setEntrySeq(Integer entrySeq) { this.entrySeq = entrySeq; } // 设置EntrySeq
    public String getAccountNo() { return accountNo; } // 获取AccountNo
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; } // 设置AccountNo
    public String getCounterpartyAccountNo() { return counterpartyAccountNo; } // 获取CounterpartyAccountNo
    public void setCounterpartyAccountNo(String counterpartyAccountNo) { this.counterpartyAccountNo = counterpartyAccountNo; } // 设置CounterpartyAccountNo
    public String getDirection() { return direction; } // 获取Direction
    public void setDirection(String direction) { this.direction = direction; } // 设置Direction
    public String getBalanceComponent() { return balanceComponent; } // 获取BalanceComponent
    public void setBalanceComponent(String balanceComponent) { this.balanceComponent = balanceComponent; } // 设置BalanceComponent
    public BigDecimal getAmount() { return amount; } // 获取Amount
    public void setAmount(BigDecimal amount) { this.amount = amount; } // 设置Amount
    public BigDecimal getBalanceBefore() { return balanceBefore; } // 获取BalanceBefore
    public void setBalanceBefore(BigDecimal balanceBefore) { this.balanceBefore = balanceBefore; } // 设置BalanceBefore
    public BigDecimal getBalanceAfter() { return balanceAfter; } // 获取BalanceAfter
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; } // 设置BalanceAfter
    public LocalDate getAccountingDate() { return accountingDate; } // 获取AccountingDate
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; } // 设置AccountingDate
    public LocalDateTime getPostedAt() { return postedAt; } // 获取PostedAt
    public void setPostedAt(LocalDateTime postedAt) { this.postedAt = postedAt; } // 设置PostedAt
    public Long getRuleVersion() { return ruleVersion; } // 获取RuleVersion
    public void setRuleVersion(Long ruleVersion) { this.ruleVersion = ruleVersion; } // 设置RuleVersion
} // 方法体/类结束
