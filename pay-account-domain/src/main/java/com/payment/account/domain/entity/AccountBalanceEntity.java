package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;

@TableName("account_balance")
public class AccountBalanceEntity extends BaseEntity {
    private String accountNo;
    private BigDecimal availableBalance;
    private BigDecimal frozenBalance;
    private BigDecimal inTransitBalance;
    private BigDecimal previousDayBalance;
    private LocalDate lastTransactionDate;
    private LocalDate accountingDate;
    private Long version;

    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public void setAvailableBalance(BigDecimal availableBalance) { this.availableBalance = availableBalance; }
    public BigDecimal getFrozenBalance() { return frozenBalance; }
    public void setFrozenBalance(BigDecimal frozenBalance) { this.frozenBalance = frozenBalance; }
    public BigDecimal getInTransitBalance() { return inTransitBalance; }
    public void setInTransitBalance(BigDecimal inTransitBalance) { this.inTransitBalance = inTransitBalance; }
    public BigDecimal getPreviousDayBalance() { return previousDayBalance; }
    public void setPreviousDayBalance(BigDecimal previousDayBalance) { this.previousDayBalance = previousDayBalance; }
    public LocalDate getLastTransactionDate() { return lastTransactionDate; }
    public void setLastTransactionDate(LocalDate lastTransactionDate) { this.lastTransactionDate = lastTransactionDate; }
    public LocalDate getAccountingDate() { return accountingDate; }
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
