package com.payment.account.core.scenario; // 声明当前类所属包为业务场景包

import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.BizType; // 引入业务类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.core.engine.PostingContext; // 引入记账上下文
import com.payment.account.core.engine.PostingEngine; // 引入记账引擎
import com.payment.account.core.support.AccountResolver; // 引入账户号解析器
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.ledger.service.LedgerPoster; // 引入总账分录构建器
import org.springframework.stereotype.Component; // 引入 Spring 组件注解

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 用户余额支付场景。
 */
@Component // 注册为 Spring 可注入组件
public class PayScenario { // 用户余额支付业务场景

    private final PostingEngine postingEngine; // 核心记账引擎
    private final AccountResolver accountResolver; // 账户号解析器
    private final AccountBalanceRepository balanceRepository; // 余额数据访问仓储
    private final LedgerPoster ledgerPoster; // 总账分录构建器

    public PayScenario(PostingEngine postingEngine, AccountResolver accountResolver, // 构造注入支付场景依赖
                       AccountBalanceRepository balanceRepository, LedgerPoster ledgerPoster) { // 余额仓储与总账构建器
        this.postingEngine = postingEngine; // 保存记账引擎引用
        this.accountResolver = accountResolver; // 保存账户解析器引用
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.ledgerPoster = ledgerPoster; // 保存总账分录构建器引用
    }

    public TxnResult execute(String bizNo, Long userId, Long merchantId, BigDecimal amount) { // 执行用户向商户支付记账
        amount = MoneyUtils.normalize(amount); // 规范化支付金额精度
        MoneyUtils.assertPositive(amount); // 校验支付金额必须为正

        String walletNo = accountResolver.requireAccountNo(OwnerType.USER, userId, AccountType.USER_WALLET); // 解析用户钱包账户号
        var balance = balanceRepository.findByAccountNo(walletNo) // 查询用户钱包当前余额
                .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, walletNo)); // 账户不存在则抛异常
        if (balance.available.compareTo(amount) < 0) { // 可用余额不足支付金额
            throw new BizException(AccountErrorCode.INSUFFICIENT_BALANCE); // 抛出余额不足异常
        }

        String merchantSettleNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, // 解析商户待结算账户号
                AccountType.MERCHANT_SETTLE); // 商户待结算账户类型

        PostingContext ctx = PostingContext.of(bizNo, BizType.PAY, userId, OwnerType.USER.getCode(), amount) // 构建支付记账上下文
                .addChange(walletNo, amount.negate()) // 用户钱包可用余额扣减
                .addChange(merchantSettleNo, amount) // 商户待结算账户可用余额增加
                .ledgerLines(ledgerPoster.build(BizType.PAY, amount, null)); // 附加支付对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }
}
