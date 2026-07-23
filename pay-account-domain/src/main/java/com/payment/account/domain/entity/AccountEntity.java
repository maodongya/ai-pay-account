package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("account")
public class AccountEntity extends BaseEntity {
    private String accountId;
    private String accountNo;
    private String ownerId;
    private String ownerType;
    private String accountType;
    private String businessDimension;
    private String currency;
    private String ledgerCellId;
    private String normalBalanceDirection;
    private String status;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;

    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getOwnerType() { return ownerType; }
    public void setOwnerType(String ownerType) { this.ownerType = ownerType; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
    public String getBusinessDimension() { return businessDimension; }
    public void setBusinessDimension(String businessDimension) { this.businessDimension = businessDimension; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getLedgerCellId() { return ledgerCellId; }
    public void setLedgerCellId(String ledgerCellId) { this.ledgerCellId = ledgerCellId; }
    public String getNormalBalanceDirection() { return normalBalanceDirection; }
    public void setNormalBalanceDirection(String normalBalanceDirection) { this.normalBalanceDirection = normalBalanceDirection; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getOpenedAt() { return openedAt; }
    public void setOpenedAt(LocalDateTime openedAt) { this.openedAt = openedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
