package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.time.LocalDateTime; // 日期时间类型

@TableName("account") // 映射 account 表
public class AccountEntity extends BaseEntity { // 账户实体
    private String accountId; // 账户业务 ID
    private String accountNo; // 账户号
    private String ownerId; // 主体 ID
    private String ownerType; // 主体类型
    private String accountType; // 账户类型
    private String businessDimension; // 业务维度
    private String currency; // 币种
    private String ledgerCellId; // 账套/账簿单元 ID
    private String normalBalanceDirection; // 正常余额方向（借/贷）
    private String status; // 状态
    private LocalDateTime openedAt; // 开户时间
    private LocalDateTime closedAt; // 销户时间

    public String getAccountId() { return accountId; } // 获取AccountId
    public void setAccountId(String accountId) { this.accountId = accountId; } // 设置AccountId
    public String getAccountNo() { return accountNo; } // 获取AccountNo
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; } // 设置AccountNo
    public String getOwnerId() { return ownerId; } // 获取OwnerId
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; } // 设置OwnerId
    public String getOwnerType() { return ownerType; } // 获取OwnerType
    public void setOwnerType(String ownerType) { this.ownerType = ownerType; } // 设置OwnerType
    public String getAccountType() { return accountType; } // 获取AccountType
    public void setAccountType(String accountType) { this.accountType = accountType; } // 设置AccountType
    public String getBusinessDimension() { return businessDimension; } // 获取BusinessDimension
    public void setBusinessDimension(String businessDimension) { this.businessDimension = businessDimension; } // 设置BusinessDimension
    public String getCurrency() { return currency; } // 获取Currency
    public void setCurrency(String currency) { this.currency = currency; } // 设置Currency
    public String getLedgerCellId() { return ledgerCellId; } // 获取LedgerCellId
    public void setLedgerCellId(String ledgerCellId) { this.ledgerCellId = ledgerCellId; } // 设置LedgerCellId
    public String getNormalBalanceDirection() { return normalBalanceDirection; } // 获取NormalBalanceDirection
    public void setNormalBalanceDirection(String normalBalanceDirection) { this.normalBalanceDirection = normalBalanceDirection; } // 设置NormalBalanceDirection
    public String getStatus() { return status; } // 获取Status
    public void setStatus(String status) { this.status = status; } // 设置Status
    public LocalDateTime getOpenedAt() { return openedAt; } // 获取OpenedAt
    public void setOpenedAt(LocalDateTime openedAt) { this.openedAt = openedAt; } // 设置OpenedAt
    public LocalDateTime getClosedAt() { return closedAt; } // 获取ClosedAt
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; } // 设置ClosedAt
} // 方法体/类结束
