package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 日期时间类型，用于记录创建时间

/**
 * 业务账分录实体。
 */
@TableName("account_entry") // 映射 account_entry 表
public class AccountEntryEntity { // 业务账分录实体类

    @TableId(type = IdType.AUTO) // 分录 ID 自增主键
    public Long entryId; // 分录 ID
    public String entryNo; // 分录号
    public String txnNo; // 关联账务事务号
    public String accountNo; // 关联账户号
    public Integer direction; // 借贷方向
    public BigDecimal amount; // 分录金额
    public BigDecimal beforeAvail; // 变动前可用余额
    public BigDecimal afterAvail; // 变动后可用余额
    public BigDecimal beforeFrozen; // 变动前冻结余额
    public BigDecimal afterFrozen; // 变动后冻结余额

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间
}
