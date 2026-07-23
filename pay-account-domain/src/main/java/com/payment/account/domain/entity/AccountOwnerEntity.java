package com.payment.account.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("account_owner")
public class AccountOwnerEntity extends BaseEntity {
    private String ownerId;
    private String ownerType;
    private String externalIdType;
    private String externalId;
    private String status;
    private String riskLevel;
    private String verificationStatus;
    private Long dataVersion;

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public String getOwnerType() { return ownerType; }
    public void setOwnerType(String ownerType) { this.ownerType = ownerType; }
    public String getExternalIdType() { return externalIdType; }
    public void setExternalIdType(String externalIdType) { this.externalIdType = externalIdType; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public Long getDataVersion() { return dataVersion; }
    public void setDataVersion(Long dataVersion) { this.dataVersion = dataVersion; }
}
