package com.payment.account.api.dto; // DTO 类所在包

import com.payment.account.common.enums.LedgerDirection; // 总账借贷方向枚举

import java.math.BigDecimal; // 高精度金额类型

/**
 * 总账分录行草稿。
 */
public record LedgerLine(
        String subjectCode, // 会计科目编码
        LedgerDirection direction, // 借贷方向
        BigDecimal amount // 分录金额
) {
}
