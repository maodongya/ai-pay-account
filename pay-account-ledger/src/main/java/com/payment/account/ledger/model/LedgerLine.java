package com.payment.account.ledger.model; // 总账分录行模型所在包

import java.math.BigDecimal; // 金额精度类型
import java.util.Objects; // 空值校验工具

public record LedgerLine(int sequence, String accountEntryId, String subjectCode, // 分录行：序号、子账分录 ID、科目编码
                         DebitCreditDirection direction, BigDecimal amount, String currency) { // 借贷方向、金额、币种
    public LedgerLine { // 紧凑构造器：字段校验与规范化
        if (sequence <= 0) throw new IllegalArgumentException("sequence must be positive"); // 序号必须为正
        Objects.requireNonNull(subjectCode, "subjectCode"); // 科目编码非空
        Objects.requireNonNull(direction, "direction"); // 借贷方向非空
        Objects.requireNonNull(amount, "amount"); // 金额非空
        Objects.requireNonNull(currency, "currency"); // 币种非空
        if (amount.signum() <= 0) throw new IllegalArgumentException("amount must be positive"); // 金额必须为正
        currency = currency.toUpperCase(); // 币种统一大写
    }
}
