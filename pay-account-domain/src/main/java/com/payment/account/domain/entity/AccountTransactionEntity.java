package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 日期时间类型，用于记录创建与更新时间

/**
 * 账务事务实体。
 */
@TableName("account_transaction") // 映射 account_transaction 表
public class AccountTransactionEntity { // 账务事务实体类

    @TableId(type = IdType.INPUT) // 事务号作为主键，由业务侧输入
    public String txnNo; // 账务事务号
    public String bizNo; // 业务单号
    public Integer bizType; // 业务类型
    public Long ownerId; // 账户主体 ID
    public Integer ownerType; // 账户主体类型
    public BigDecimal totalAmount; // 事务总金额
    public Integer status; // 事务状态
    public String memo; // 备注

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT_UPDATE) // 插入与更新时自动填充
    public LocalDateTime updateTime; // 更新时间
}
