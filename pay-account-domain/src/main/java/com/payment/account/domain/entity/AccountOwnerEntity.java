package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举

import java.time.LocalDateTime; // 日期时间类型，用于记录创建与更新时间

/**
 * 账户主体实体。
 */
@TableName("account_owner") // 映射 account_owner 表
public class AccountOwnerEntity { // 账户主体实体类

    @TableId(type = IdType.INPUT) // 主体 ID 作为主键，由业务侧输入
    public Long ownerId; // 账户主体 ID
    public Integer ownerType; // 账户主体类型
    public String ownerName; // 主体名称
    public Integer status; // 主体状态
    public String extInfo; // 扩展信息 JSON

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT_UPDATE) // 插入与更新时自动填充
    public LocalDateTime updateTime; // 更新时间
}
