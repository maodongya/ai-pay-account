package com.payment.account.api.service;

import com.payment.account.api.command.PostingCommands.MerchantDebitCommand;
import com.payment.account.api.command.PostingCommands.MerchantDeductCommand;
import com.payment.account.api.command.PostingCommands.MerchantFreezeCommand;
import com.payment.account.api.command.PostingCommands.MerchantSettleCommand;
import com.payment.account.api.command.PostingCommands.MerchantUnfreezeCommand;
import com.payment.account.api.command.PostingCommands.PayCommand;
import com.payment.account.api.command.PostingCommands.RechargeCommand;
import com.payment.account.api.command.PostingCommands.RefundCommand;
import com.payment.account.api.command.PostingCommands.UnifiedPostingCommand;
import com.payment.account.api.result.ApiResults.PostingResult;

public interface PostingService {
    PostingResult recharge(RechargeCommand command);

    PostingResult pay(PayCommand command);

    PostingResult refund(RefundCommand command);

    PostingResult settleMerchant(MerchantSettleCommand command);

    PostingResult freezeMerchantFunds(MerchantFreezeCommand command);

    PostingResult unfreezeMerchantFunds(MerchantUnfreezeCommand command);

    PostingResult deductMerchantFrozenFunds(MerchantDeductCommand command);

    PostingResult debitMerchantSettlement(MerchantDebitCommand command);

    PostingResult post(UnifiedPostingCommand command);
}
