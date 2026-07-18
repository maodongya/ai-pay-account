package com.payment.account.core.scenario; // 声明当前类所属包为业务场景包

import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.BizType; // 引入业务类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.core.engine.PostingContext; // 引入记账上下文
import com.payment.account.core.engine.PostingEngine; // 引入记账引擎
import com.payment.account.core.support.AccountResolver; // 引入账户号解析器
import com.payment.account.ledger.service.LedgerPoster; // 引入总账分录构建器
import org.springframework.stereotype.Component; // 引入 Spring 组件注解

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 用户充值场景。
 */
@Component // 注册为 Spring 可注入组件
public class RechargeScenario { // 用户钱包充值业务场景

    private final PostingEngine postingEngine; // 核心记账引擎
    private final AccountResolver accountResolver; // 账户号解析器
    private final LedgerPoster ledgerPoster; // 总账分录构建器

    public RechargeScenario(PostingEngine postingEngine, AccountResolver accountResolver, LedgerPoster ledgerPoster) { // 构造注入场景依赖
        this.postingEngine = postingEngine; // 保存记账引擎引用
        this.accountResolver = accountResolver; // 保存账户解析器引用
        this.ledgerPoster = ledgerPoster; // 保存总账分录构建器引用
    }

    public TxnResult execute(String bizNo, Long userId, BigDecimal amount) { // 执行用户充值记账
        amount = MoneyUtils.normalize(amount); // 规范化充值金额精度
        MoneyUtils.assertPositive(amount); // 校验充值金额必须为正

        String walletNo = accountResolver.requireAccountNo(OwnerType.USER, userId, AccountType.USER_WALLET); // 解析用户钱包账户号
        PostingContext ctx = PostingContext.of(bizNo, BizType.RECHARGE, userId, OwnerType.USER.getCode(), amount) // 构建充值记账上下文
                .addChange(walletNo, amount) // 用户钱包可用余额增加
                .ledgerLines(ledgerPoster.build(BizType.RECHARGE, amount, null)); // 附加充值对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }
}
