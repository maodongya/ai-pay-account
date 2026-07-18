package com.payment.account.ledger.service; // 总账过账器所在包

import com.payment.account.common.constants.SubjectCodes; // 会计科目常量
import com.payment.account.common.enums.BizType; // 业务类型枚举
import com.payment.account.common.enums.LedgerDirection; // 借贷方向枚举
import com.payment.account.common.util.MoneyUtils; // 金额规范化工具
import com.payment.account.api.dto.LedgerLine; // 总账分录行 DTO
import org.springframework.stereotype.Component; // Spring 组件注解

import java.math.BigDecimal; // 高精度金额类型
import java.util.ArrayList; // 可变列表实现
import java.util.List; // 列表接口

/**
 * 按业务类型生成复式总账分录行。
 */
@Component // 注册为 Spring 组件
public class LedgerPoster { // 总账过账器，按业务类型生成分录

    public List<LedgerLine> build(BizType bizType, BigDecimal amount, BigDecimal platformFee) { // 构建复式分录行
        amount = MoneyUtils.normalize(amount); // 规范化交易金额
        platformFee = platformFee == null ? BigDecimal.ZERO : MoneyUtils.normalize(platformFee); // 规范化平台手续费，空则置零

        return switch (bizType) { // 按业务类型匹配分录模板
            case RECHARGE -> List.of( // 充值：备付金借、用户负债贷
                    line(SubjectCodes.RESERVE, LedgerDirection.DEBIT, amount), // 备付金科目借方
                    line(SubjectCodes.USER_LIABILITY, LedgerDirection.CREDIT, amount)); // 用户负债科目贷方
            case PAY -> List.of( // 支付：用户负债借、商户应付贷
                    line(SubjectCodes.USER_LIABILITY, LedgerDirection.DEBIT, amount), // 用户负债科目借方
                    line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.CREDIT, amount)); // 商户应付科目贷方
            case REFUND -> List.of( // 退款：商户应付借、用户负债贷
                    line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.DEBIT, amount), // 商户应付科目借方
                    line(SubjectCodes.USER_LIABILITY, LedgerDirection.CREDIT, amount)); // 用户负债科目贷方
            case SETTLE_CREDIT -> buildSettleCredit(amount, platformFee); // 结算入账，含平台手续费
            case SETTLE_DEDUCT -> List.of( // 结算扣款：商户应付借、备付金贷
                    line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.DEBIT, amount), // 商户应付科目借方
                    line(SubjectCodes.RESERVE, LedgerDirection.CREDIT, amount)); // 备付金科目贷方
            case SETTLE_FREEZE, SETTLE_UNFREEZE -> List.of( // 冻结/解冻：商户应付内部划转
                    line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.DEBIT, amount), // 商户应付科目借方
                    line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.CREDIT, amount)); // 商户应付科目贷方
            default -> throw new IllegalArgumentException("Unsupported ledger bizType: " + bizType); // 不支持的业务类型
        };
    }

    private List<LedgerLine> buildSettleCredit(BigDecimal merchantAmount, BigDecimal platformFee) { // 构建结算入账分录
        List<LedgerLine> lines = new ArrayList<>(); // 初始化分录行列表
        BigDecimal total = merchantAmount.add(platformFee); // 计算备付金借方总额
        lines.add(line(SubjectCodes.RESERVE, LedgerDirection.DEBIT, total)); // 备付金科目借方
        lines.add(line(SubjectCodes.MERCHANT_PAYABLE, LedgerDirection.CREDIT, merchantAmount)); // 商户应付科目贷方
        if (platformFee.compareTo(BigDecimal.ZERO) > 0) { // 平台手续费大于零时
            lines.add(line(SubjectCodes.FEE_INCOME, LedgerDirection.CREDIT, platformFee)); // 手续费收入科目贷方
        }
        return lines; // 返回分录行列表
    }

    private LedgerLine line(String subject, LedgerDirection direction, BigDecimal amount) { // 创建单条分录行
        return new LedgerLine(subject, direction, amount); // 构造并返回分录行对象
    }
}
