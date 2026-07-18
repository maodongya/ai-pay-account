package com.payment.account.access.controller; // 用户钱包控制器所在包

import com.payment.account.api.dto.PayRequest; // 支付请求 DTO
import com.payment.account.api.dto.RechargeRequest; // 充值请求 DTO
import com.payment.account.api.dto.RefundRequest; // 退款请求 DTO
import com.payment.account.api.dto.TxnResult; // 交易结果 DTO
import com.payment.account.api.service.AccountTxnService; // 账户交易服务接口
import com.payment.account.common.model.ApiResponse; // 统一 API 响应包装
import jakarta.validation.Valid; // 请求参数校验注解
import org.springframework.web.bind.annotation.PostMapping; // POST 请求映射
import org.springframework.web.bind.annotation.RequestBody; // 请求体参数注解
import org.springframework.web.bind.annotation.RequestMapping; // 类级路径映射
import org.springframework.web.bind.annotation.RestController; // REST 控制器注解

@RestController // 声明 REST 控制器
@RequestMapping("/api/v1/wallet") // 钱包 API 基础路径
public class WalletController { // 用户钱包充值、支付、退款控制器

    private final AccountTxnService txnService; // 账户交易服务依赖

    public WalletController(AccountTxnService txnService) { // 构造注入交易服务
        this.txnService = txnService; // 保存服务引用
    }

    @PostMapping("/recharge") // 充值接口
    public ApiResponse<TxnResult> recharge(@Valid @RequestBody RechargeRequest request) { // 处理充值请求
        return ApiResponse.ok(txnService.recharge(request.getBizNo(), request.getUserId(), request.getAmount())); // 调用充值并返回结果
    }

    @PostMapping("/pay") // 支付接口
    public ApiResponse<TxnResult> pay(@Valid @RequestBody PayRequest request) { // 处理支付请求
        return ApiResponse.ok(txnService.pay(request.getBizNo(), request.getUserId(),
                request.getMerchantId(), request.getAmount())); // 调用支付并返回结果
    }

    @PostMapping("/refund") // 退款接口
    public ApiResponse<TxnResult> refund(@Valid @RequestBody RefundRequest request) { // 处理退款请求
        return ApiResponse.ok(txnService.refund(request.getBizNo(), request.getUserId(),
                request.getMerchantId(), request.getAmount())); // 调用退款并返回结果
    }
}
