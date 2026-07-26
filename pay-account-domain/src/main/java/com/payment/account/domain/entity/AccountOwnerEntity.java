package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解

@TableName("account_owner") // 映射 account_owner 表
public class AccountOwnerEntity extends BaseEntity { // 账户主体实体
    private String ownerId; // 主体 ID
    private String ownerType; // 主体类型
    private String externalIdType; // 外部 ID 类型
    private String externalId; // 外部 ID
    private String status; // 状态
    private String riskLevel; // 风险等级
    private String verificationStatus; // 实名/验证状态
    private Long dataVersion; // 数据版本号

    public String getOwnerId() { return ownerId; } // 获取OwnerId
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; } // 设置OwnerId
    public String getOwnerType() { return ownerType; } // 获取OwnerType
    public void setOwnerType(String ownerType) { this.ownerType = ownerType; } // 设置OwnerType
    public String getExternalIdType() { return externalIdType; } // 获取ExternalIdType
    public void setExternalIdType(String externalIdType) { this.externalIdType = externalIdType; } // 设置ExternalIdType
    public String getExternalId() { return externalId; } // 获取ExternalId
    public void setExternalId(String externalId) { this.externalId = externalId; } // 设置ExternalId
    public String getStatus() { return status; } // 获取Status
    public void setStatus(String status) { this.status = status; } // 设置Status
    public String getRiskLevel() { return riskLevel; } // 获取RiskLevel
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; } // 设置RiskLevel
    public String getVerificationStatus() { return verificationStatus; } // 获取VerificationStatus
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; } // 设置VerificationStatus
    public Long getDataVersion() { return dataVersion; } // 获取DataVersion
    public void setDataVersion(Long dataVersion) { this.dataVersion = dataVersion; } // 设置DataVersion
} // 方法体/类结束
