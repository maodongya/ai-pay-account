package com.payment.account.core.scenario; // 声明当前类所属包为业务场景包

import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.BizType; // 引入业务类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.core.engine.PostingContext; // 引入记账上下文
import com.payment.account.core.engine.PostingEngine; // 引入记账引擎
import com.payment.account.core.support.AccountResolver; // 引入账户号解析器
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.ledger.service.LedgerPoster; // 引入总账分录构建器
import org.springframework.stereotype.Component; // 引入 Spring 组件注解

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 商户清算与提现相关场景。
 */
@Component // 注册为 Spring 可注入组件
public class MerchantSettleScenario { // 商户清算入账、冻结与扣减等业务场景

    private static final long PLATFORM_OWNER_ID = 0L; // 平台主体固定 ID

    private final PostingEngine postingEngine; // 核心记账引擎
    private final AccountResolver accountResolver; // 账户号解析器
    private final AccountBalanceRepository balanceRepository; // 余额数据访问仓储
    private final LedgerPoster ledgerPoster; // 总账分录构建器

    public MerchantSettleScenario(PostingEngine postingEngine, AccountResolver accountResolver, // 构造注入商户清算场景依赖
                                  AccountBalanceRepository balanceRepository, // 余额仓储
                                  LedgerPoster ledgerPoster) { // 总账分录构建器
        this.postingEngine = postingEngine; // 保存记账引擎引用
        this.accountResolver = accountResolver; // 保存账户解析器引用
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.ledgerPoster = ledgerPoster; // 保存总账分录构建器引用
    }

    public TxnResult credit(String bizNo, Long merchantId, BigDecimal amount, BigDecimal platformFee) { // 商户清算入账并可选收取平台手续费
        amount = MoneyUtils.normalize(amount); // 规范化清算入账金额
        platformFee = platformFee == null ? BigDecimal.ZERO : MoneyUtils.normalize(platformFee); // 平台手续费为空则视为零并规范化
        MoneyUtils.assertPositive(amount); // 校验清算金额必须为正

        String merchantSettleNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, // 解析商户待结算账户号
                AccountType.MERCHANT_SETTLE); // 商户待结算账户类型
        String feeIncomeNo = accountResolver.requireAccountNo(OwnerType.PLATFORM, PLATFORM_OWNER_ID, // 解析平台手续费收入账户号
                AccountType.PLATFORM_FEE_INCOME); // 平台手续费收入账户类型

        PostingContext ctx = PostingContext.of(bizNo, BizType.SETTLE_CREDIT, merchantId, // 构建清算入账记账上下文
                OwnerType.MERCHANT.getCode(), amount) // 主体为商户，金额为清算总额
                .addChange(merchantSettleNo, amount); // 商户待结算账户增加清算金额
        if (platformFee.compareTo(BigDecimal.ZERO) > 0) { // 若存在正数平台手续费
            ctx.addChange(feeIncomeNo, platformFee); // 平台手续费收入账户增加对应金额
        }
        ctx.ledgerLines(ledgerPoster.build(BizType.SETTLE_CREDIT, amount, platformFee)); // 附加清算入账对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }

    public TxnResult freeze(String bizNo, Long merchantId, BigDecimal amount) { // 提现前冻结商户待结算余额
        return transferBetweenMerchantAccounts(bizNo, BizType.SETTLE_FREEZE, merchantId, amount, // 从待结算账户转入冻结账户
                AccountType.MERCHANT_SETTLE, AccountType.MERCHANT_FROZEN, true); // 需校验来源账户可用余额
    }

    public TxnResult unfreeze(String bizNo, Long merchantId, BigDecimal amount) { // 解冻商户冻结余额回待结算账户
        return transferBetweenMerchantAccounts(bizNo, BizType.SETTLE_UNFREEZE, merchantId, amount, // 从冻结账户转回待结算账户
                AccountType.MERCHANT_FROZEN, AccountType.MERCHANT_SETTLE, true); // 需校验冻结账户可用余额
    }

    public TxnResult deductFrozen(String bizNo, Long merchantId, BigDecimal amount) { // 从冻结账户扣减已提现金额
        amount = MoneyUtils.normalize(amount); // 规范化扣减金额
        MoneyUtils.assertPositive(amount); // 校验扣减金额必须为正
        String frozenNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, AccountType.MERCHANT_FROZEN); // 解析商户冻结账户号
        ensureAvailable(frozenNo, amount); // 校验冻结账户可用余额充足

        PostingContext ctx = PostingContext.of(bizNo, BizType.SETTLE_DEDUCT, merchantId, // 构建冻结扣减记账上下文
                OwnerType.MERCHANT.getCode(), amount) // 主体为商户
                .addChange(frozenNo, amount.negate()) // 冻结账户可用余额扣减
                .ledgerLines(ledgerPoster.build(BizType.SETTLE_DEDUCT, amount, null)); // 附加冻结扣减对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }

    public TxnResult debitSettle(String bizNo, Long merchantId, BigDecimal amount) { // 直接从商户待结算账户扣减
        amount = MoneyUtils.normalize(amount); // 规范化扣减金额
        MoneyUtils.assertPositive(amount); // 校验扣减金额必须为正
        String settleNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, AccountType.MERCHANT_SETTLE); // 解析商户待结算账户号
        ensureAvailable(settleNo, amount); // 校验待结算账户可用余额充足

        PostingContext ctx = PostingContext.of(bizNo, BizType.REFUND, merchantId, OwnerType.MERCHANT.getCode(), amount) // 构建待结算扣减上下文，复用 REFUND 业务类型
                .addChange(settleNo, amount.negate()) // 待结算账户可用余额扣减
                .ledgerLines(ledgerPoster.build(BizType.REFUND, amount, null)); // 附加扣减对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }

    private TxnResult transferBetweenMerchantAccounts(String bizNo, BizType bizType, Long merchantId, // 商户内部账户间转账通用方法
                                                      BigDecimal amount, AccountType from, AccountType to, // 来源与目标账户类型
                                                      boolean checkBalance) { // 是否校验来源账户余额
        amount = MoneyUtils.normalize(amount); // 规范化转账金额
        MoneyUtils.assertPositive(amount); // 校验转账金额必须为正
        String fromNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, from); // 解析来源账户号
        String toNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, to); // 解析目标账户号
        if (checkBalance) { // 若需要校验余额
            ensureAvailable(fromNo, amount); // 校验来源账户可用余额充足
        }

        PostingContext ctx = PostingContext.of(bizNo, bizType, merchantId, OwnerType.MERCHANT.getCode(), amount) // 构建商户内部转账上下文
                .addChange(fromNo, amount.negate()) // 来源账户扣减
                .addChange(toNo, amount) // 目标账户增加
                .ledgerLines(ledgerPoster.build(bizType, amount, null)); // 附加对应业务的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }

    private void ensureAvailable(String accountNo, BigDecimal amount) { // 校验账户可用余额是否充足
        var balance = balanceRepository.findByAccountNo(accountNo).orElseThrow(); // 查询账户余额，不存在则抛异常
        if (balance.available.compareTo(amount) < 0) { // 可用余额小于所需金额
            throw new com.payment.account.common.exception.BizException( // 抛出余额不足业务异常
                    com.payment.account.common.exception.AccountErrorCode.INSUFFICIENT_BALANCE); // 使用余额不足错误码
        }
    }
}
