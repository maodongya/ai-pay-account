package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.math.BigDecimal; // 金额类型
import java.time.LocalDateTime; // 日期时间类型

@TableName("freeze_record") // 映射 freeze_record 表
public class FreezeRecordEntity extends BaseEntity { // 冻结记录实体
    private String freezeNo; // 冻结单号
    private String accountNo; // 账户号
    private BigDecimal originalAmount; // 原始冻结金额
    private BigDecimal releasedAmount; // 已解冻金额
    private BigDecimal deductedAmount; // 已扣划金额
    private BigDecimal remainingAmount; // 剩余冻结金额
    private String freezeReason; // 冻结原因
    private LocalDateTime expiresAt; // 冻结过期时间
    private String status; // 状态
    private String transactionNo; // 交易号
    private Long version; // 乐观锁版本号

    public String getFreezeNo() { return freezeNo; } // 获取FreezeNo
    public void setFreezeNo(String freezeNo) { this.freezeNo = freezeNo; } // 设置FreezeNo
    public String getAccountNo() { return accountNo; } // 获取AccountNo
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; } // 设置AccountNo
    public BigDecimal getOriginalAmount() { return originalAmount; } // 获取OriginalAmount
    public void setOriginalAmount(BigDecimal originalAmount) { this.originalAmount = originalAmount; } // 设置OriginalAmount
    public BigDecimal getReleasedAmount() { return releasedAmount; } // 获取ReleasedAmount
    public void setReleasedAmount(BigDecimal releasedAmount) { this.releasedAmount = releasedAmount; } // 设置ReleasedAmount
    public BigDecimal getDeductedAmount() { return deductedAmount; } // 获取DeductedAmount
    public void setDeductedAmount(BigDecimal deductedAmount) { this.deductedAmount = deductedAmount; } // 设置DeductedAmount
    public BigDecimal getRemainingAmount() { return remainingAmount; } // 获取RemainingAmount
    public void setRemainingAmount(BigDecimal remainingAmount) { this.remainingAmount = remainingAmount; } // 设置RemainingAmount
    public String getFreezeReason() { return freezeReason; } // 获取FreezeReason
    public void setFreezeReason(String freezeReason) { this.freezeReason = freezeReason; } // 设置FreezeReason
    public LocalDateTime getExpiresAt() { return expiresAt; } // 获取ExpiresAt
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; } // 设置ExpiresAt
    public String getStatus() { return status; } // 获取Status
    public void setStatus(String status) { this.status = status; } // 设置Status
    public String getTransactionNo() { return transactionNo; } // 获取TransactionNo
    public void setTransactionNo(String transactionNo) { this.transactionNo = transactionNo; } // 设置TransactionNo
    public Long getVersion() { return version; } // 获取Version
    public void setVersion(Long version) { this.version = version; } // 设置Version
} // 方法体/类结束
