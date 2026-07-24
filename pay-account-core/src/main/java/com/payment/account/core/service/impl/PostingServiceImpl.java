package com.payment.account.core.service.impl; // 过账服务实现包

import com.payment.account.api.command.PostingCommands.MerchantDebitCommand; // 商户借记命令
import com.payment.account.api.command.PostingCommands.MerchantDeductCommand; // 商户扣减冻结命令
import com.payment.account.api.command.PostingCommands.MerchantFreezeCommand; // 商户冻结命令
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand; // 商户结算命令
import com.payment.account.api.command.PostingCommands.MerchantUnfreezeCommand; // 商户解冻命令
import com.payment.account.api.command.PostingCommands.PayCommand; // 支付命令
import com.payment.account.api.command.PostingCommands.RechargeCommand; // 充值命令
import com.payment.account.api.command.PostingCommands.RefundCommand; // 退款命令
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand; // 统一过账命令
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果
import com.payment.account.api.service.PostingService; // 过账服务接口
import com.payment.account.common.exception.AccountErrorCode; // 错误码
import com.payment.account.common.exception.BizException; // 业务异常
import com.payment.account.core.engine.PostingEngine; // 过账引擎
import org.springframework.stereotype.Service; // Spring 服务注解

@Service // 注册为 Spring Bean
public class PostingServiceImpl implements PostingService { // 过账服务门面，委托给 PostingEngine
    private final PostingEngine postingEngine; // 核心过账引擎

    public PostingServiceImpl(PostingEngine postingEngine) { // 构造注入过账引擎
        this.postingEngine = postingEngine; // 保存引擎引用
    }

    @Override
    public PostingResult recharge(RechargeCommand command) { // 充值接口实现
        return postingEngine.recharge(command); // 委托引擎执行充值过账
    }

    @Override
    public PostingResult pay(PayCommand command) { // 支付接口实现
        return postingEngine.pay(command); // 委托引擎执行支付过账
    }

    @Override
    public PostingResult refund(RefundCommand command) { // 退款接口（未实现）
        throw notImplemented(); // 抛未实现异常
    }

    @Override
    public PostingResult settleMerchant(MerchantSettleCommand command) { // 商户结算接口实现
        return postingEngine.settleMerchant(command); // 委托引擎执行结算过账
    }

    @Override
    public PostingResult freezeMerchantFunds(MerchantFreezeCommand command) { // 商户冻结接口实现
        return postingEngine.freezeMerchantFunds(command); // 委托引擎执行冻结过账
    }

    @Override
    public PostingResult unfreezeMerchantFunds(MerchantUnfreezeCommand command) { // 商户解冻接口实现
        return postingEngine.unfreezeMerchantFunds(command); // 委托引擎执行解冻过账
    }

    @Override
    public PostingResult deductMerchantFrozenFunds(MerchantDeductCommand command) { // 扣减冻结接口实现
        return postingEngine.deductMerchantFrozenFunds(command); // 委托引擎执行扣减过账
    }

    @Override
    public PostingResult debitMerchantSettlement(MerchantDebitCommand command) { // 商户借记接口实现
        return postingEngine.debitMerchantSettlement(command); // 委托引擎执行扣款过账
    }

    @Override
    public PostingResult post(UnifiedPostingCommand command) { // 统一过账（未实现）
        throw notImplemented(); // 抛未实现异常
    }

    private static BizException notImplemented() { // 统一未实现异常工厂
        return new BizException(AccountErrorCode.POSTING_RULE_NOT_FOUND, "Scenario not implemented yet"); // 记账规则未找到
    }
}
