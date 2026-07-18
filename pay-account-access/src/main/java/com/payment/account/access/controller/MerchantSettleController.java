package com.payment.account.access.controller; // 商户结算控制器所在包

import com.payment.account.api.dto.SettleAmountRequest; // 结算金额请求 DTO
import com.payment.account.api.dto.TxnResult; // 交易结果 DTO
import com.payment.account.api.service.AccountTxnService; // 账户交易服务接口
import com.payment.account.common.model.ApiResponse; // 统一 API 响应包装
import jakarta.validation.Valid; // 请求参数校验注解
import org.springframework.web.bind.annotation.PostMapping; // POST 请求映射
import org.springframework.web.bind.annotation.RequestBody; // 请求体参数注解
import org.springframework.web.bind.annotation.RequestMapping; // 类级路径映射
import org.springframework.web.bind.annotation.RestController; // REST 控制器注解

import java.math.BigDecimal; // 高精度金额类型

@RestController // 声明 REST 控制器
@RequestMapping("/api/v1/merchant/settle") // 商户结算 API 基础路径
public class MerchantSettleController { // 商户结算与提现控制器

    private final AccountTxnService txnService; // 账户交易服务依赖

    public MerchantSettleController(AccountTxnService txnService) { // 构造注入交易服务
        this.txnService = txnService; // 保存服务引用
    }

    @PostMapping("/credit") // 结算入账接口
    public ApiResponse<TxnResult> credit(@Valid @RequestBody SettleAmountRequest request) { // 处理结算入账请求
        BigDecimal fee = request.getPlatformFee() == null ? BigDecimal.ZERO : request.getPlatformFee(); // 平台手续费为空则置零
        return ApiResponse.ok(txnService.creditMerchantSettle(request.getBizNo(), request.getMerchantId(),
                request.getAmount(), fee)); // 调用结算入账并返回结果
    }

    @PostMapping("/freeze") // 提现冻结接口
    public ApiResponse<TxnResult> freeze(@Valid @RequestBody SettleAmountRequest request) { // 处理提现冻结请求
        return ApiResponse.ok(txnService.freezeForWithdraw(request.getBizNo(), request.getMerchantId(),
                request.getAmount())); // 调用冻结服务并返回结果
    }

    @PostMapping("/deduct") // 冻结扣款接口
    public ApiResponse<TxnResult> deduct(@Valid @RequestBody SettleAmountRequest request) { // 处理冻结扣款请求
        return ApiResponse.ok(txnService.deductFrozen(request.getBizNo(), request.getMerchantId(),
                request.getAmount())); // 调用扣款服务并返回结果
    }

    @PostMapping("/unfreeze") // 解冻接口
    public ApiResponse<TxnResult> unfreeze(@Valid @RequestBody SettleAmountRequest request) { // 处理解冻请求
        return ApiResponse.ok(txnService.unfreeze(request.getBizNo(), request.getMerchantId(),
                request.getAmount())); // 调用解冻服务并返回结果
    }

    @PostMapping("/debit") // 结算扣款接口
    public ApiResponse<TxnResult> debit(@Valid @RequestBody SettleAmountRequest request) { // 处理结算扣款请求
        return ApiResponse.ok(txnService.debitMerchantSettle(request.getBizNo(), request.getMerchantId(),
                request.getAmount())); // 调用结算扣款并返回结果
    }
}
