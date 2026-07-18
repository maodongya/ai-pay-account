package com.payment.account.api.service; // 服务接口所在包

import com.payment.account.api.dto.TxnResult; // 账务事务结果 DTO

import java.math.BigDecimal; // 高精度金额类型

/**
 * 账务事务服务契约。
 */
public interface AccountTxnService {

    TxnResult recharge(String bizNo, Long userId, BigDecimal amount); // 用户充值

    TxnResult pay(String bizNo, Long userId, Long merchantId, BigDecimal amount); // 用户余额支付

    TxnResult refund(String bizNo, Long userId, Long merchantId, BigDecimal amount); // 退款

    TxnResult creditMerchantSettle(String bizNo, Long merchantId, BigDecimal amount, BigDecimal platformFee); // 商户结算入账

    TxnResult freezeForWithdraw(String bizNo, Long merchantId, BigDecimal amount); // 提现冻结

    TxnResult deductFrozen(String bizNo, Long merchantId, BigDecimal amount); // 扣减冻结金额

    TxnResult unfreeze(String bizNo, Long merchantId, BigDecimal amount); // 解冻金额

    TxnResult debitMerchantSettle(String bizNo, Long merchantId, BigDecimal amount); // 商户结算扣款
}
