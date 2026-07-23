package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("account_transaction")
public class AccountTransactionEntity extends BaseEntity {
    private String transactionNo;
    private String requestId;
    private String bizNo;
    private String bizType;
    private String eventType;
    private String requestDigest;
    private String originalTransactionNo;
    private String ledgerCellId;
    private LocalDateTime occurredAt;
    private LocalDateTime receivedAt;
    private LocalDate accountingDate;
    private String status;
    private String failureCode;
    private String failureSummary;

    public String getTransactionNo() { return transactionNo; }
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }
    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getRequestDigest() { return requestDigest; }
    public void setRequestDigest(String requestDigest) { this.requestDigest = requestDigest; }
    public String getOriginalTransactionNo() { return originalTransactionNo; }
    public void setOriginalTransactionNo(String originalTransactionNo) { this.originalTransactionNo = originalTransactionNo; }
    public String getLedgerCellId() { return ledgerCellId; }
    public void setLedgerCellId(String ledgerCellId) { this.ledgerCellId = ledgerCellId; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }
    public LocalDate getAccountingDate() { return accountingDate; }
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFailureCode() { return failureCode; }
    public void setFailureCode(String failureCode) { this.failureCode = failureCode; }
    public String getFailureSummary() { return failureSummary; }
    public void setFailureSummary(String failureSummary) { this.failureSummary = failureSummary; }
}
