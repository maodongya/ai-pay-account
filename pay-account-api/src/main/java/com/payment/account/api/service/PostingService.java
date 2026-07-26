package com.payment.account.api.service; // 过账写服务接口所在包

import com.payment.account.api.command.PostingCommands.MerchantDebitCommand; // 商户结算扣款命令
import com.payment.account.api.command.PostingCommands.MerchantDeductCommand; // 商户冻结扣减命令
import com.payment.account.api.command.PostingCommands.MerchantFreezeCommand; // 商户冻结命令
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand; // 商户结算命令
import com.payment.account.api.command.PostingCommands.MerchantUnfreezeCommand; // 商户解冻命令
import com.payment.account.api.command.PostingCommands.PayCommand; // 支付命令
import com.payment.account.api.command.PostingCommands.RechargeCommand; // 充值命令
import com.payment.account.api.command.PostingCommands.RefundCommand; // 退款命令
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand; // 统一过账命令
import com.payment.account.api.result.ApiResults.PostingResult; // 过账结果 DTO

public interface PostingService { // 过账写侧应用服务契约
    PostingResult recharge(RechargeCommand command); // 用户充值

    PostingResult pay(PayCommand command); // 用户支付

    PostingResult refund(RefundCommand command); // 退款

    PostingResult settleMerchant(MerchantSettleCommand command); // 商户结算入账

    PostingResult freezeMerchantFunds(MerchantFreezeCommand command); // 冻结商户资金

    PostingResult unfreezeMerchantFunds(MerchantUnfreezeCommand command); // 解冻商户资金

    PostingResult deductMerchantFrozenFunds(MerchantDeductCommand command); // 扣减商户冻结资金

    PostingResult debitMerchantSettlement(MerchantDebitCommand command); // 商户结算户扣款

    PostingResult post(UnifiedPostingCommand command); // 统一事件驱动过账
}
