package com.payment.account.core.engine; // 声明当前类所属包为记账引擎包

import com.payment.account.api.dto.LedgerLine; // 引入总账分录行 DTO
import com.payment.account.common.enums.LedgerDirection; // 引入借贷方向枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.common.util.MoneyUtils; // 引入金额校验工具

import java.math.BigDecimal; // 引入高精度金额类型
import java.util.List; // 引入列表接口

/**
 * 记账前校验：借贷平衡、金额合法。
 */
public final class PostingValidator { // 记账前置校验工具类，禁止继承

    private PostingValidator() { // 私有构造，禁止实例化
    }

    public static void validate(PostingContext ctx) { // 校验记账上下文完整性与合法性
        if (ctx.getBizNo() == null || ctx.getBizType() == null) { // 业务单号与业务类型不可为空
            throw new BizException(AccountErrorCode.INVALID_PARAM, "bizNo/bizType required"); // 参数缺失时抛出非法参数异常
        }
        MoneyUtils.assertPositive(ctx.getTotalAmount()); // 校验总金额必须为正数
        if (ctx.getBalanceChanges().isEmpty()) { // 余额变动列表不可为空
            throw new BizException(AccountErrorCode.INVALID_PARAM, "balance changes empty"); // 无余额变动时抛出非法参数异常
        }
        validateLedgerBalanced(ctx.getLedgerLines()); // 校验总账分录借贷平衡
    }

    public static void validateLedgerBalanced(List<LedgerLine> lines) { // 校验总账分录借贷是否平衡
        if (lines == null || lines.size() < 2) { // 分录行数至少为两条
            throw new BizException(AccountErrorCode.LEDGER_UNBALANCED, "ledger lines < 2"); // 分录不足时抛出借贷不平异常
        }
        BigDecimal debit = BigDecimal.ZERO; // 初始化借方合计
        BigDecimal credit = BigDecimal.ZERO; // 初始化贷方合计
        for (LedgerLine line : lines) { // 遍历每条总账分录
            MoneyUtils.assertPositive(line.amount()); // 校验分录金额必须为正
            if (line.direction() == LedgerDirection.DEBIT) { // 若为借方分录
                debit = debit.add(line.amount()); // 累加借方金额
            } else { // 否则为贷方分录
                credit = credit.add(line.amount()); // 累加贷方金额
            }
        }
        if (debit.compareTo(credit) != 0) { // 借方合计与贷方合计必须相等
            throw new BizException(AccountErrorCode.LEDGER_UNBALANCED, // 不平衡时抛出借贷不平异常
                    "debit=" + debit + " credit=" + credit); // 异常信息携带借贷合计值
        }
    }
}
