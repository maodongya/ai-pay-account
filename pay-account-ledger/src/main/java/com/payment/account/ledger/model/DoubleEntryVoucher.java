package com.payment.account.ledger.model; // 复式记账凭证模型所在包

import java.time.LocalDate; // 会计日期
import java.util.List; // 分录行列表
import java.util.Objects; // 空值校验工具

public record DoubleEntryVoucher(String tenantId, String voucherNo, String transactionNo, // 复式凭证：租户、凭证号、交易号
                                 LocalDate accountingDate, String accountingPeriod, // 会计日与会计期间
                                 long ruleVersion, List<LedgerLine> lines) { // 规则版本与分录行列表
    public DoubleEntryVoucher { // 紧凑构造器：参数校验与不可变拷贝
        Objects.requireNonNull(tenantId, "tenantId"); // 租户 ID 非空
        Objects.requireNonNull(voucherNo, "voucherNo"); // 凭证号非空
        Objects.requireNonNull(transactionNo, "transactionNo"); // 交易号非空
        Objects.requireNonNull(accountingDate, "accountingDate"); // 会计日非空
        Objects.requireNonNull(accountingPeriod, "accountingPeriod"); // 会计期间非空
        lines = List.copyOf(Objects.requireNonNull(lines, "lines")); // 分录行非空并拷贝为不可变列表
        if (lines.size() < 2) throw new IllegalArgumentException("a voucher requires at least two lines"); // 至少两行分录
    }
}
