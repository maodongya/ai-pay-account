package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举

import java.time.LocalDateTime; // 日期时间类型，用于记录创建与更新时间

/**
 * 逻辑账户实体。
 */
@TableName("account") // 映射 account 表
public class AccountEntity { // 逻辑账户实体类

    @TableId(type = IdType.INPUT) // 账户号作为主键，由业务侧输入
    public String accountNo; // 账户号
    public Long ownerId; // 账户主体 ID
    public Integer ownerType; // 账户主体类型
    public Integer accountType; // 账户类型
    public String currency; // 币种
    public Integer status; // 账户状态

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT_UPDATE) // 插入与更新时自动填充
    public LocalDateTime updateTime; // 更新时间
}
