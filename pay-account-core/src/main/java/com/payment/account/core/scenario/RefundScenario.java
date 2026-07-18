package com.payment.account.core.scenario; // 声明当前类所属包为业务场景包

import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.common.enums.AccountType; // 引入账户类型枚举
import com.payment.account.common.enums.BizType; // 引入业务类型枚举
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.core.engine.PostingContext; // 引入记账上下文
import com.payment.account.core.engine.PostingEngine; // 引入记账引擎
import com.payment.account.core.support.AccountResolver; // 引入账户号解析器
import com.payment.account.domain.entity.MerchantPayableSuspendEntity; // 引入商户应付挂账实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.domain.repository.MerchantPayableSuspendRepository; // 引入商户挂账仓储接口
import com.payment.account.ledger.service.LedgerPoster; // 引入总账分录构建器
import org.springframework.stereotype.Component; // 引入 Spring 组件注解
import org.springframework.transaction.annotation.Transactional; // 引入声明式事务注解

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 退款场景：商户扣减、用户入账；余额不足时挂账。
 */
@Component // 注册为 Spring 可注入组件
public class RefundScenario { // 退款业务场景，支持商户余额不足挂账

    private final PostingEngine postingEngine; // 核心记账引擎
    private final AccountResolver accountResolver; // 账户号解析器
    private final AccountBalanceRepository balanceRepository; // 余额数据访问仓储
    private final MerchantPayableSuspendRepository suspendRepository; // 商户应付挂账仓储
    private final LedgerPoster ledgerPoster; // 总账分录构建器

    public RefundScenario(PostingEngine postingEngine, AccountResolver accountResolver, // 构造注入退款场景依赖
                          AccountBalanceRepository balanceRepository, // 余额仓储
                          MerchantPayableSuspendRepository suspendRepository, // 挂账仓储
                          LedgerPoster ledgerPoster) { // 总账分录构建器
        this.postingEngine = postingEngine; // 保存记账引擎引用
        this.accountResolver = accountResolver; // 保存账户解析器引用
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.suspendRepository = suspendRepository; // 保存挂账仓储引用
        this.ledgerPoster = ledgerPoster; // 保存总账分录构建器引用
    }

    @Transactional(rollbackFor = Exception.class) // 退款与挂账记录在同一事务中提交
    public TxnResult execute(String bizNo, Long userId, Long merchantId, BigDecimal amount) { // 执行退款记账
        amount = MoneyUtils.normalize(amount); // 规范化退款金额精度
        MoneyUtils.assertPositive(amount); // 校验退款金额必须为正

        String merchantSettleNo = accountResolver.requireAccountNo(OwnerType.MERCHANT, merchantId, // 解析商户待结算账户号
                AccountType.MERCHANT_SETTLE); // 商户待结算账户类型
        var merchantBal = balanceRepository.findByAccountNo(merchantSettleNo).orElseThrow(); // 查询商户待结算余额，不存在则抛异常
        if (merchantBal.available.compareTo(amount) < 0) { // 商户可用余额不足以覆盖退款
            recordSuspend(bizNo, merchantId, amount); // 记录应付挂账，允许后续补扣
        }

        String walletNo = accountResolver.requireAccountNo(OwnerType.USER, userId, AccountType.USER_WALLET); // 解析用户钱包账户号
        PostingContext ctx = PostingContext.of(bizNo, BizType.REFUND, merchantId, OwnerType.MERCHANT.getCode(), amount) // 构建退款记账上下文，主体为商户
                .addChange(merchantSettleNo, amount.negate()) // 商户待结算账户扣减
                .addChange(walletNo, amount) // 用户钱包入账
                .ledgerLines(ledgerPoster.build(BizType.REFUND, amount, null)); // 附加退款对应的复式总账分录
        return postingEngine.post(ctx); // 提交记账并返回结果
    }

    private void recordSuspend(String bizNo, Long merchantId, BigDecimal amount) { // 记录商户应付挂账信息
        if (suspendRepository.findByBizNo(bizNo).isPresent()) { // 若该业务单号已存在挂账记录
            return; // 幂等跳过，避免重复挂账
        }
        MerchantPayableSuspendEntity suspend = new MerchantPayableSuspendEntity(); // 创建挂账实体
        suspend.merchantId = merchantId; // 设置商户 ID
        suspend.bizNo = bizNo; // 设置关联业务单号
        suspend.suspendAmount = amount; // 设置挂账金额
        suspend.settledAmount = MoneyUtils.normalize(BigDecimal.ZERO); // 已清算金额初始为零
        suspend.status = 0; // 挂账状态初始为待处理
        suspendRepository.save(suspend); // 持久化挂账记录
    }
}
