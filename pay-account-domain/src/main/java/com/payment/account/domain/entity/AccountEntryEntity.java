package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("account_entry")
public class AccountEntryEntity extends BaseEntity {
    private String entryId;
    private String transactionNo;
    private Integer entrySeq;
    private String accountNo;
    private String counterpartyAccountNo;
    private String direction;
    private String balanceComponent;
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private LocalDate accountingDate;
    private LocalDateTime postedAt;
    private Long ruleVersion;

    public String getEntryId() { return entryId; }
    public void setEntryId(String entryId) { this.entryId = entryId; }
    public String getTransactionNo() { return transactionNo; }
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; }
    public Integer getEntrySeq() { return entrySeq; }
    public void setEntrySeq(Integer entrySeq) { this.entrySeq = entrySeq; }
    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getCounterpartyAccountNo() { return counterpartyAccountNo; }
    public void setCounterpartyAccountNo(String counterpartyAccountNo) { this.counterpartyAccountNo = counterpartyAccountNo; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public String getBalanceComponent() { return balanceComponent; }
    public void setBalanceComponent(String balanceComponent) { this.balanceComponent = balanceComponent; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public void setBalanceBefore(BigDecimal balanceBefore) { this.balanceBefore = balanceBefore; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }
    public LocalDate getAccountingDate() { return accountingDate; }
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; }
    public LocalDateTime getPostedAt() { return postedAt; }
    public void setPostedAt(LocalDateTime postedAt) { this.postedAt = postedAt; }
    public Long getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(Long ruleVersion) { this.ruleVersion = ruleVersion; }
}
