package com.payment.account.domain.entity; // 领域实体类所在包

import com.baomidou.mybatisplus.annotation.FieldFill; // 字段自动填充策略枚举
import com.baomidou.mybatisplus.annotation.IdType; // 主键生成策略枚举
import com.baomidou.mybatisplus.annotation.TableId; // 主键字段注解
import com.baomidou.mybatisplus.annotation.TableName; // 表名映射注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDateTime; // 日期时间类型，用于记录创建时间

/**
 * 商户应付挂账实体。
 */
@TableName("merchant_payable_suspend") // 映射 merchant_payable_suspend 表
public class MerchantPayableSuspendEntity { // 商户应付挂账实体类

    @TableId(type = IdType.AUTO) // 挂账记录 ID 自增主键
    public Long id; // 挂账记录 ID
    public Long merchantId; // 商户 ID
    public String bizNo; // 业务单号
    public BigDecimal suspendAmount; // 挂账金额
    public BigDecimal settledAmount; // 已结算金额
    public Integer status; // 挂账状态

    @com.baomidou.mybatisplus.annotation.TableField(fill = FieldFill.INSERT) // 插入时自动填充
    public LocalDateTime createTime; // 创建时间
}
