package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;

@TableName("ledger_entry")
public class LedgerEntryEntity extends BaseEntity {
    private String ledgerEntryId;
    private String voucherNo;
    private Integer entrySeq;
    private String transactionNo;
    private String accountEntryId;
    private String subjectCode;
    private String direction;
    private BigDecimal amount;
    private String currency;
    private LocalDate accountingDate;
    private String accountingPeriod;
    private Long ruleVersion;
    private String erpSyncStatus;

    public String getLedgerEntryId() { return ledgerEntryId; }
    public void setLedgerEntryId(String ledgerEntryId) { this.ledgerEntryId = ledgerEntryId; }
    public String getVoucherNo() { return voucherNo; }
    public void setVoucherNo(String voucherNo) { this.voucherNo = voucherNo; }
    public Integer getEntrySeq() { return entrySeq; }
    public void setEntrySeq(Integer entrySeq) { this.entrySeq = entrySeq; }
    public String getTransactionNo() { return transactionNo; }
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; }
    public String getAccountEntryId() { return accountEntryId; }
    public void setAccountEntryId(String accountEntryId) { this.accountEntryId = accountEntryId; }
    public String getSubjectCode() { return subjectCode; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getAccountingDate() { return accountingDate; }
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; }
    public String getAccountingPeriod() { return accountingPeriod; }
    public void setAccountingPeriod(String accountingPeriod) { this.accountingPeriod = accountingPeriod; }
    public Long getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(Long ruleVersion) { this.ruleVersion = ruleVersion; }
    public String getErpSyncStatus() { return erpSyncStatus; }
    public void setErpSyncStatus(String erpSyncStatus) { this.erpSyncStatus = erpSyncStatus; }
}
