package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 日期类型，用于业务日期
import java.time.LocalDateTime; // 日期时间类型，用于记录创建时间

/**
 * 总账分录实体。
 */
@TableName("ledger_entry") // 映射 ledger_entry 表
public class LedgerEntryEntity { // 总账分录实体类

    @TableId(type = IdType.AUTO) // 总账分录 ID 自增主键
    public Long ledgerId; // 总账分录 ID
    public String ledgerNo; // 总账分录号
    public String txnNo; // 关联账务事务号
    public String subjectCode; // 会计科目编码
    public Integer direction; // 借贷方向
    public BigDecimal amount; // 分录金额
    public LocalDate bizDate; // 业务日期
    public Integer syncStatus; // 同步状态

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间
}
