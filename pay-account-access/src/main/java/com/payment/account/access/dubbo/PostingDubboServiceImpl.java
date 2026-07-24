package com.payment.account.access.dubbo; // Dubbo 接入层：写操作过账

import com.payment.account.api.command.PostingCommands.MerchantDebitCommand; // 商户借记命令
import com.payment.account.api.command.PostingCommands.MerchantDeductCommand; // 商户扣减冻结命令
import com.payment.account.api.command.PostingCommands.MerchantFreezeCommand; // 商户冻结命令
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand; // 商户结算命令
import com.payment.account.api.command.PostingCommands.MerchantUnfreezeCommand; // 商户解冻命令
import com.payment.account.api.command.PostingCommands.PayCommand; // 支付命令
import com.payment.account.api.command.PostingCommands.RechargeCommand; // 充值命令
import com.payment.account.api.command.PostingCommands.RefundCommand; // 退款命令
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand; // 统一过账命令
import com.payment.account.api.dubbo.PostingDubboService; // 过账 Dubbo 接口
import com.payment.account.api.dubbo.RpcContractConstants; // RPC 常量
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果
import com.payment.account.core.service.impl.PostingServiceImpl; // 核心过账服务（注入具体类避免 Dubbo 自调用）
import org.apache.dubbo.config.annotation.DubboService; // Dubbo 服务注解

@DubboService(group = RpcContractConstants.WRITE_GROUP, version = RpcContractConstants.VERSION, retries = 0) // 写组 account-write
public class PostingDubboServiceImpl implements PostingDubboService { // 过账 Dubbo 提供者
    private final PostingServiceImpl postingService; // 本地过账服务

    public PostingDubboServiceImpl(PostingServiceImpl postingService) { // 构造注入
        this.postingService = postingService; // 保存引用
    }

    @Override
    public PostingResult recharge(RechargeCommand command) { // RPC：充值
        return postingService.recharge(command); // 委托 core 层
    }

    @Override
    public PostingResult pay(PayCommand command) { // RPC：支付
        return postingService.pay(command); // 委托 core 层
    }

    @Override
    public PostingResult refund(RefundCommand command) { // RPC：退款（core 未实现）
        return postingService.refund(command); // 委托 core 层
    }

    @Override
    public PostingResult settleMerchant(MerchantSettleCommand command) { // RPC：商户结算
        return postingService.settleMerchant(command); // 委托 core 层
    }

    @Override
    public PostingResult freezeMerchantFunds(MerchantFreezeCommand command) { // RPC：冻结
        return postingService.freezeMerchantFunds(command); // 委托 core 层
    }

    @Override
    public PostingResult unfreezeMerchantFunds(MerchantUnfreezeCommand command) { // RPC：解冻
        return postingService.unfreezeMerchantFunds(command); // 委托 core 层
    }

    @Override
    public PostingResult deductMerchantFrozenFunds(MerchantDeductCommand command) { // RPC：扣减冻结
        return postingService.deductMerchantFrozenFunds(command); // 委托 core 层
    }

    @Override
    public PostingResult debitMerchantSettlement(MerchantDebitCommand command) { // RPC：商户借记
        return postingService.debitMerchantSettlement(command); // 委托 core 层
    }

    @Override
    public PostingResult post(UnifiedPostingCommand command) { // RPC：统一过账
        return postingService.post(command); // 委托 core 层
    }
}
