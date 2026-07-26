package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.IdType; // MyBatis-Plus 主键策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // MyBatis-Plus 主键注解
import java.time.LocalDateTime; // 日期时间类型

public abstract class BaseEntity { // 实体/仓储抽象基类
    @TableId(type = IdType.AUTO) // 自增主键
    private Long id; // 自增主键
    private String tenantId; // 租户 ID
    private LocalDateTime createdAt; // 创建时间
    private LocalDateTime updatedAt; // 更新时间
    public Long getId() { return id; } // 获取Id
    public void setId(Long id) { this.id = id; } // 设置Id
    public String getTenantId() { return tenantId; } // 获取TenantId
    public void setTenantId(String tenantId) { this.tenantId = tenantId; } // 设置TenantId
    public LocalDateTime getCreatedAt() { return createdAt; } // 获取CreatedAt
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; } // 设置CreatedAt
    public LocalDateTime getUpdatedAt() { return updatedAt; } // 获取UpdatedAt
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; } // 设置UpdatedAt
} // 方法体/类结束
