package com.payment.account.ledger.balance; // 总账借贷平衡校验包

import com.payment.account.ledger.model.DebitCreditDirection; // 借贷方向枚举
import com.payment.account.ledger.model.DoubleEntryVoucher; // 复式凭证
import com.payment.account.ledger.model.LedgerLine; // 凭证分录行
import java.math.BigDecimal; // 金额
import java.util.HashMap; // 哈希映射（按币种汇总）
import java.util.HashSet; // 哈希集合（行序号去重）
import java.util.Map; // Map 接口
import java.util.Set; // Set 接口

public final class DebitCreditBalanceValidator { // 总账借贷平衡校验器（不可继承）
    public void validate(DoubleEntryVoucher voucher) { // 校验一张凭证是否借贷平衡
        Map<String, BigDecimal> debits = new HashMap<>(); // 各币种借方合计
        Map<String, BigDecimal> credits = new HashMap<>(); // 各币种贷方合计
        Set<Integer> sequences = new HashSet<>(); // 已出现的行序号
        for (LedgerLine line : voucher.lines()) { // 遍历凭证每一行
            if (!sequences.add(line.sequence())) { // 行序号重复
                throw new UnbalancedVoucherException("duplicate line sequence: " + line.sequence()); // 抛不平衡异常
            }
            Map<String, BigDecimal> side = line.direction() == DebitCreditDirection.DEBIT ? debits : credits; // 选借/贷侧汇总表
            side.merge(line.currency(), line.amount(), BigDecimal::add); // 按币种累加金额
        }
        Set<String> currencies = new HashSet<>(debits.keySet()); // 收集所有出现过的币种
        currencies.addAll(credits.keySet()); // 合并贷方侧币种
        for (String currency : currencies) { // 逐币种校验
            BigDecimal debit = debits.getOrDefault(currency, BigDecimal.ZERO); // 借方合计，缺省 0
            BigDecimal credit = credits.getOrDefault(currency, BigDecimal.ZERO); // 贷方合计，缺省 0
            if (debit.compareTo(credit) != 0) { // 借贷不等
                throw new UnbalancedVoucherException( // 抛出不平衡详情
                        "voucher " + voucher.voucherNo() + " is unbalanced for " + currency
                                + ": debit=" + debit + ", credit=" + credit);
            }
        }
    }
}
