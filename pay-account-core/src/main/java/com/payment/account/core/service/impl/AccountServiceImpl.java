package com.payment.account.core.service.impl; // 声明当前类所属包为核心服务实现包

import com.payment.account.api.dto.AccountEntryDTO; // 引入业务账流水 DTO
import com.payment.account.api.dto.AccountDTO; // 引入账户信息 DTO
import com.payment.account.api.dto.BalanceDTO; // 引入余额信息 DTO
import com.payment.account.api.dto.OpenAccountRequest; // 引入开户请求 DTO
import com.payment.account.api.dto.OpenAccountResult; // 引入开户结果 DTO
import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.api.service.AccountService; // 引入账户服务 API 接口
import com.payment.account.api.service.AccountTxnService; // 引入账户事务服务 API 接口
import com.payment.account.common.enums.OwnerType; // 引入主体类型枚举
import com.payment.account.core.scenario.MerchantSettleScenario; // 引入商户清算场景
import com.payment.account.core.scenario.PayScenario; // 引入支付场景
import com.payment.account.core.scenario.RechargeScenario; // 引入充值场景
import com.payment.account.core.scenario.RefundScenario; // 引入退款场景
import com.payment.account.core.service.AccountOpenService; // 引入开户服务
import com.payment.account.core.service.AccountQueryService; // 引入查询服务
import org.springframework.stereotype.Service; // 引入 Spring 服务注解

import java.math.BigDecimal; // 引入高精度金额类型
import java.util.List; // 引入列表接口

/**
 * 账户服务门面，委托开户、查询与各业务场景。
 */
@Service // 注册为 Spring 业务服务
public class AccountServiceImpl implements AccountService, AccountTxnService { // 账户服务门面，统一对外暴露 API

    private final AccountOpenService openService; // 开户服务
    private final AccountQueryService queryService; // 查询服务
    private final RechargeScenario rechargeScenario; // 充值场景
    private final PayScenario payScenario; // 支付场景
    private final RefundScenario refundScenario; // 退款场景
    private final MerchantSettleScenario merchantSettleScenario; // 商户清算场景

    public AccountServiceImpl(AccountOpenService openService, // 构造注入门面所需全部依赖
                              AccountQueryService queryService, // 查询服务
                              RechargeScenario rechargeScenario, // 充值场景
                              PayScenario payScenario, // 支付场景
                              RefundScenario refundScenario, // 退款场景
                              MerchantSettleScenario merchantSettleScenario) { // 商户清算场景
        this.openService = openService; // 保存开户服务引用
        this.queryService = queryService; // 保存查询服务引用
        this.rechargeScenario = rechargeScenario; // 保存充值场景引用
        this.payScenario = payScenario; // 保存支付场景引用
        this.refundScenario = refundScenario; // 保存退款场景引用
        this.merchantSettleScenario = merchantSettleScenario; // 保存商户清算场景引用
    }

    @Override // 实现 AccountService 接口方法
    public OpenAccountResult openAccount(OpenAccountRequest request) { // 对外提供开户能力
        return openService.openAccount(request); // 委托开户服务处理
    }

    @Override // 实现 AccountService 接口方法
    public List<AccountDTO> listAccounts(OwnerType ownerType, Long ownerId) { // 对外提供账户列表查询
        return queryService.listAccounts(ownerType, ownerId); // 委托查询服务处理
    }

    @Override // 实现 AccountService 接口方法
    public BalanceDTO getBalance(String accountNo) { // 对外提供余额查询
        return queryService.getBalance(accountNo); // 委托查询服务处理
    }

    @Override // 实现 AccountService 接口方法
    public List<AccountEntryDTO> listEntries(String accountNo, int limit) { // 对外提供业务账流水查询
        return queryService.listEntries(accountNo, limit); // 委托查询服务处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult recharge(String bizNo, Long userId, BigDecimal amount) { // 对外提供用户充值
        return rechargeScenario.execute(bizNo, userId, amount); // 委托充值场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult pay(String bizNo, Long userId, Long merchantId, BigDecimal amount) { // 对外提供用户支付
        return payScenario.execute(bizNo, userId, merchantId, amount); // 委托支付场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult refund(String bizNo, Long userId, Long merchantId, BigDecimal amount) { // 对外提供退款
        return refundScenario.execute(bizNo, userId, merchantId, amount); // 委托退款场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult creditMerchantSettle(String bizNo, Long merchantId, BigDecimal amount, BigDecimal platformFee) { // 对外提供商户清算入账
        return merchantSettleScenario.credit(bizNo, merchantId, amount, platformFee); // 委托商户清算场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult freezeForWithdraw(String bizNo, Long merchantId, BigDecimal amount) { // 对外提供提现前冻结
        return merchantSettleScenario.freeze(bizNo, merchantId, amount); // 委托商户清算场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult deductFrozen(String bizNo, Long merchantId, BigDecimal amount) { // 对外提供冻结账户扣减
        return merchantSettleScenario.deductFrozen(bizNo, merchantId, amount); // 委托商户清算场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult unfreeze(String bizNo, Long merchantId, BigDecimal amount) { // 对外提供解冻
        return merchantSettleScenario.unfreeze(bizNo, merchantId, amount); // 委托商户清算场景处理
    }

    @Override // 实现 AccountTxnService 接口方法
    public TxnResult debitMerchantSettle(String bizNo, Long merchantId, BigDecimal amount) { // 对外提供待结算账户扣减
        return merchantSettleScenario.debitSettle(bizNo, merchantId, amount); // 委托商户清算场景处理
    }
}
