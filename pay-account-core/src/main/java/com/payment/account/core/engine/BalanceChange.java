package com.payment.account.core.engine; // 声明当前类所属包为记账引擎包

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 单账户余额变动草稿。
 */
public record BalanceChange( // 定义单账户余额变动不可变记录
        String accountNo, // 目标账户号
        BigDecimal availableDelta, // 可用余额变动量
        BigDecimal frozenDelta, // 冻结余额变动量
        BigDecimal inTransitDelta // 在途余额变动量
) { // 记录组件结束
}
