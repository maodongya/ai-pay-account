package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.time.LocalDate; // 日期类型
import java.time.LocalDateTime; // 日期时间类型

@TableName("account_transaction") // 映射 account_transaction 表
public class AccountTransactionEntity extends BaseEntity { // 交易头实体
    private String transactionNo; // 交易号
    private String requestId; // 请求 ID（幂等）
    private String bizNo; // 业务单号
    private String bizType; // 业务类型
    private String eventType; // 事件类型
    private String requestDigest; // 请求摘要（幂等校验）
    private String originalTransactionNo; // 原交易号（冲正等）
    private String ledgerCellId; // 账套/账簿单元 ID
    private LocalDateTime occurredAt; // 业务发生时间
    private LocalDateTime receivedAt; // 系统接收时间
    private LocalDate accountingDate; // 会计日
    private String status; // 状态
    private String failureCode; // 失败错误码
    private String failureSummary; // 失败摘要

    public String getTransactionNo() { return transactionNo; } // 获取TransactionNo
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; } // 设置TransactionNo
    public String getRequestId() { return requestId; } // 获取RequestId
    public void setRequestId(String requestId) { this.requestId = requestId; } // 设置RequestId
    public String getBizNo() { return bizNo; } // 获取BizNo
    public void setBizNo(String bizNo) { this.bizNo = bizNo; } // 设置BizNo
    public String getBizType() { return bizType; } // 获取BizType
    public void setBizType(String bizType) { this.bizType = bizType; } // 设置BizType
    public String getEventType() { return eventType; } // 获取EventType
    public void setEventType(String eventType) { this.eventType = eventType; } // 设置EventType
    public String getRequestDigest() { return requestDigest; } // 获取RequestDigest
    public void setRequestDigest(String requestDigest) { this.requestDigest = requestDigest; } // 设置RequestDigest
    public String getOriginalTransactionNo() { return originalTransactionNo; } // 获取OriginalTransactionNo
    public void setOriginalTransactionNo(String originalTransactionNo) { this.originalTransactionNo = originalTransactionNo; } // 设置OriginalTransactionNo
    public String getLedgerCellId() { return ledgerCellId; } // 获取LedgerCellId
    public void setLedgerCellId(String ledgerCellId) { this.ledgerCellId = ledgerCellId; } // 设置LedgerCellId
    public LocalDateTime getOccurredAt() { return occurredAt; } // 获取OccurredAt
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; } // 设置OccurredAt
    public LocalDateTime getReceivedAt() { return receivedAt; } // 获取ReceivedAt
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; } // 设置ReceivedAt
    public LocalDate getAccountingDate() { return accountingDate; } // 获取AccountingDate
    public void setAccountingDate(LocalDate accountingDate) { this.accountingDate = accountingDate; } // 设置AccountingDate
    public String getStatus() { return status; } // 获取Status
    public void setStatus(String status) { this.status = status; } // 设置Status
    public String getFailureCode() { return failureCode; } // 获取FailureCode
    public void setFailureCode(String failureCode) { this.failureCode = failureCode; } // 设置FailureCode
    public String getFailureSummary() { return failureSummary; } // 获取FailureSummary
    public void setFailureSummary(String failureSummary) { this.failureSummary = failureSummary; } // 设置FailureSummary
} // 方法体/类结束
