package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 日期时间类型，用于记录更新时间

/**
 * 账户余额实体。
 */
@TableName("account_balance") // 映射 account_balance 表
public class AccountBalanceEntity { // 账户余额实体类

    @TableId(type = IdType.INPUT) // 账户号作为主键，由业务侧输入
    public String accountNo; // 账户号
    public BigDecimal available; // 可用余额
    public BigDecimal frozen; // 冻结余额
    public BigDecimal inTransit; // 在途余额
    public Integer version; // 乐观锁版本号

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT_UPDATE) // 插入与更新时自动填充
    public LocalDateTime updateTime; // 更新时间
}
