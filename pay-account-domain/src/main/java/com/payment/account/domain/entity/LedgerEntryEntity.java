package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.math.BigDecimal; // 金额类型
import java.time.LocalDate; // 日期类型

@TableName("ledger_entry") // 映射 ledger_entry 表
public class LedgerEntryEntity extends BaseEntity { // 总账分录实体
    private String ledgerEntryId; // 总账分录 ID
    private String voucherNo; // 凭证号
    private Integer entrySeq; // 分录序号
    private String transactionNo; // 交易号
    private String accountEntryId; // 关联子账分录 ID
    private String subjectCode; // 会计科目代码
    private String direction; // 方向（借/贷）
    private BigDecimal amount; // 金额
    private String currency; // 币种
    private LocalDate accountingDate; // 会计日
    private String accountingPeriod; // 会计期间
    private Long ruleVersion; // 规则版本号
    private String erpSyncStatus; // ERP 同步状态

    public String getLedgerEntryId() { return ledgerEntryId; } // 获取LedgerEntryId
    public void setLedgerEntryId(String ledgerEntryId) { this.ledgerEntryId = ledgerEntryId; } // 设置LedgerEntryId
    public String getVoucherNo() { return voucherNo; } // 获取VoucherNo
    public void setVoucherNo(String voucherNo) { this.voucherNo = voucherNo; } // 设置VoucherNo
    public Integer getEntrySeq() { return entrySeq; } // 获取EntrySeq
    public void setEntrySeq(Integer entrySeq) { this.entrySeq = entrySeq; } // 设置EntrySeq
    public String getTransactionNo() { return transactionNo; } // 获取TransactionNo
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; } // 设置TransactionNo
    public String getAccountEntryId() { return accountEntryId; } // 获取AccountEntryId
    public void setAccountEntryId(String accountEntryId) { this.accountEntryId = accountEntryId; } // 设置AccountEntryId
    public String getSubjectCode() { return subjectCode; } // 获取SubjectCode
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; } // 设置SubjectCode
    public String getDirection() { return direction; } // 获取Direction
    public void setDirection(String direction) { this.direction = direction; } // 设置Direction
    public BigDecimal getAmount() { return amount; } // 获取Amount
    public void setAmount(BigDecimal amount) { this.amount = amount; } // 设置Amount
    public String getCurrency() { return currency; } // 获取Currency
    public void setCurrency(String currency) { this.currency = currency; } // 设置Currency
    public LocalDate getAccountingDate() { return accountingDate; } // 获取AccountingDate
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; } // 设置AccountingDate
    public String getAccountingPeriod() { return accountingPeriod; } // 获取AccountingPeriod
    public void setAccountingPeriod(String accountingPeriod) { this.accountingPeriod = accountingPeriod; } // 设置AccountingPeriod
    public Long getRuleVersion() { return ruleVersion; } // 获取RuleVersion
    public void setRuleVersion(Long ruleVersion) { this.ruleVersion = ruleVersion; } // 设置RuleVersion
    public String getErpSyncStatus() { return erpSyncStatus; } // 获取ErpSyncStatus
    public void setErpSyncStatus(String erpSyncStatus) { this.erpSyncStatus = erpSyncStatus; } // 设置ErpSyncStatus
} // 方法体/类结束
