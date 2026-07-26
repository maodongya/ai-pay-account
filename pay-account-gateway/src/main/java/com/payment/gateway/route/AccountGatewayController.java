package com.payment.gateway.route; // 声明当前类所属的包名

import com.payment.gateway.dubbo.AccountDubboClientAdapter; // 导入 Dubbo 客户端适配器
import com.payment.gateway.dubbo.AccountDubboClientAdapter.MerchantMoneyCommand; // 导入商户资金命令记录
import com.payment.gateway.dubbo.AccountDubboClientAdapter.MoneyCommand; // 导入用户资金命令记录
import com.payment.gateway.dubbo.AccountDubboClientAdapter.OpenAccountCommand; // 导入开户命令记录
import com.payment.gateway.dubbo.AccountDubboClientAdapter.PaymentCommand; // 导入支付命令记录
import com.payment.gateway.dubbo.AccountDubboClientAdapter.RefundCommand; // 导入退款命令记录
import com.payment.gateway.dubbo.AccountDubboClientAdapter.SettleCreditCommand; // 导入商户结算入账命令记录
import jakarta.validation.Valid; // 导入嵌套对象校验注解
import jakarta.validation.constraints.DecimalMin; // 导入最小金额校验注解
import jakarta.validation.constraints.Max; // 导入最大值校验注解
import jakarta.validation.constraints.Min; // 导入最小值校验注解
import jakarta.validation.constraints.NotBlank; // 导入非空字符串校验注解
import jakarta.validation.constraints.NotNull; // 导入非空校验注解
import org.springframework.web.bind.annotation.GetMapping; // 导入 GET 映射注解
import org.springframework.web.bind.annotation.PostMapping; // 导入 POST 映射注解
import org.springframework.web.bind.annotation.RequestBody; // 导入请求体绑定注解
import org.springframework.web.bind.annotation.RequestMapping; // 导入类级路径映射注解
import org.springframework.web.bind.annotation.RequestParam; // 导入查询参数绑定注解
import org.springframework.web.bind.annotation.RestController; // 导入 REST 控制器注解
import reactor.core.publisher.Mono; // 导入 Reactor 响应式单值类型

import java.math.BigDecimal; // 导入高精度金额类型
import java.time.Instant; // 导入时间点类型

@RestController // 标记为 REST 控制器，返回值直接序列化为 JSON
@RequestMapping("/api/v1") // 所有接口统一前缀 /api/v1
public class AccountGatewayController { // 账务网关 HTTP 路由控制器

    private final AccountDubboClientAdapter client; // Dubbo 客户端适配器，转发到账务核心

    public AccountGatewayController(AccountDubboClientAdapter client) { // 构造器注入 Dubbo 适配器
        this.client = client; // 保存适配器引用
    }

    @PostMapping("/account/open") // POST 开户接口
    public Mono<Object> openAccount(@Valid @RequestBody OpenAccountBody body) { // 校验请求体并开户
        return client.openAccount(new OpenAccountCommand( // 转换为内部命令并调用 Dubbo
                body.bizNo(), // 业务单号
                body.ownerType(), // 账户所有者类型
                body.ownerId(), // 账户所有者 ID
                body.accountType(), // 账户类型
                body.currency(), // 币种
                body.businessDimension(), // 业务维度
                body.subAccountDimension())); // 子账户维度
    }

    @GetMapping("/account/list") // GET 账户列表查询接口
    public Mono<Object> listAccounts( // 按所有者条件查询账户列表
            @RequestParam @NotBlank String ownerType, // 所有者类型，必填
            @RequestParam @NotBlank String ownerId, // 所有者 ID，必填
            @RequestParam(required = false) String accountType, // 账户类型，可选
            @RequestParam(required = false) String currency) { // 币种，可选
        return client.listAccounts(ownerType, ownerId, accountType, currency); // 转发到 Dubbo 查询
    }

    @GetMapping("/account/balance") // GET 账户余额查询接口
    public Mono<Object> balance(@RequestParam @NotBlank String accountNo) { // 按账号查询余额
        return client.balance(accountNo); // 转发到 Dubbo 强一致余额查询
    }

    @GetMapping("/account/entries") // GET 账户流水查询接口
    public Mono<Object> entries( // 按时间范围分页查询流水
            @RequestParam @NotBlank String accountNo, // 账号，必填
            @RequestParam Instant from, // 起始时间
            @RequestParam Instant to, // 结束时间
            @RequestParam(required = false) String cursor, // 分页游标，可选
            @RequestParam(defaultValue = "100") @Min(1) @Max(500) int limit) { // 每页条数，默认 100，范围 1-500
        return client.entries(accountNo, from, to, cursor, limit); // 转发到 Dubbo 流水查询
    }

    @PostMapping("/wallet/recharge") // POST 用户充值接口
    public Mono<Object> recharge(@Valid @RequestBody UserMoneyBody body) { // 校验请求体并充值
        return client.recharge(new MoneyCommand(body.bizNo(), body.userId(), body.amount(), body.currency())); // 构造命令并调用 Dubbo
    }

    @PostMapping("/wallet/pay") // POST 用户支付接口
    public Mono<Object> pay(@Valid @RequestBody PaymentBody body) { // 校验请求体并支付
        return client.pay(new PaymentCommand( // 构造支付命令
                body.bizNo(), body.userId(), body.merchantId(), body.amount(), body.currency())); // 转发到 Dubbo
    }

    @PostMapping("/wallet/refund") // POST 用户退款接口
    public Mono<Object> refund(@Valid @RequestBody RefundBody body) { // 校验请求体并退款
        return client.refund(new RefundCommand( // 构造退款命令
                body.bizNo(), // 退款业务单号
                body.originalPayBizNo(), // 原支付业务单号
                body.userId(), // 用户 ID
                body.merchantId(), // 商户 ID
                body.amount(), // 退款金额
                body.currency())); // 币种
    }

    @PostMapping("/merchant/settle/credit") // POST 商户结算入账接口
    public Mono<Object> settleCredit(@Valid @RequestBody SettleCreditBody body) { // 校验请求体并结算入账
        return client.creditMerchantSettle(new SettleCreditCommand( // 构造结算入账命令
                body.bizNo(), // 业务单号
                body.merchantId(), // 商户 ID
                body.amount(), // 结算金额
                body.platformFee(), // 平台手续费
                body.currency(), // 币种
                body.settlementBatchNo())); // 结算批次号
    }

    @PostMapping("/merchant/settle/freeze") // POST 商户提现冻结接口
    public Mono<Object> freeze(@Valid @RequestBody MerchantMoneyBody body) { // 校验请求体并冻结资金
        return client.freezeForWithdraw(toCommand(body)); // 转换为命令并调用 Dubbo
    }

    @PostMapping("/merchant/settle/deduct") // POST 商户冻结扣款接口
    public Mono<Object> deduct(@Valid @RequestBody MerchantMoneyBody body) { // 校验请求体并扣减冻结
        return client.deductFrozen(toCommand(body)); // 转换为命令并调用 Dubbo
    }

    @PostMapping("/merchant/settle/unfreeze") // POST 商户解冻接口
    public Mono<Object> unfreeze(@Valid @RequestBody MerchantMoneyBody body) { // 校验请求体并解冻
        return client.unfreeze(toCommand(body)); // 转换为命令并调用 Dubbo
    }

    @PostMapping("/merchant/settle/debit") // POST 商户结算扣款接口
    public Mono<Object> debit(@Valid @RequestBody MerchantMoneyBody body) { // 校验请求体并扣款
        return client.debitMerchantSettle(toCommand(body)); // 转换为命令并调用 Dubbo
    }

    private MerchantMoneyCommand toCommand(MerchantMoneyBody body) { // 将 HTTP 请求体转换为内部商户资金命令
        return new MerchantMoneyCommand( // 构造 MerchantMoneyCommand
                body.bizNo(), // 业务单号
                body.merchantId(), // 商户 ID
                body.freezeBizNo(), // 冻结业务单号
                body.amount(), // 金额
                body.currency(), // 币种
                body.reason()); // 原因说明
    }

    public record OpenAccountBody( // 开户 HTTP 请求体
            @NotBlank String bizNo, // 业务单号，必填
            @NotBlank String ownerType, // 所有者类型，必填
            @NotBlank String ownerId, // 所有者 ID，必填
            @NotBlank String accountType, // 账户类型，必填
            String currency, // 币种，可选
            String businessDimension, // 业务维度，可选
            String subAccountDimension) { // 子账户维度，可选
    }

    public record UserMoneyBody( // 用户资金类 HTTP 请求体（充值等）
            @NotBlank String bizNo, // 业务单号，必填
            @NotBlank String userId, // 用户 ID，必填
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount, // 金额，必须大于 0
            String currency) { // 币种，可选
    }

    public record PaymentBody( // 支付 HTTP 请求体
            @NotBlank String bizNo, // 业务单号，必填
            @NotBlank String userId, // 用户 ID，必填
            @NotBlank String merchantId, // 商户 ID，必填
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount, // 支付金额，必须大于 0
            String currency) { // 币种，可选
    }

    public record RefundBody( // 退款 HTTP 请求体
            @NotBlank String bizNo, // 退款业务单号，必填
            @NotBlank String originalPayBizNo, // 原支付业务单号，必填
            @NotBlank String userId, // 用户 ID，必填
            @NotBlank String merchantId, // 商户 ID，必填
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount, // 退款金额，必须大于 0
            String currency) { // 币种，可选
    }

    public record MerchantMoneyBody( // 商户资金类 HTTP 请求体（冻结/扣款/解冻等）
            @NotBlank String bizNo, // 业务单号，必填
            @NotBlank String merchantId, // 商户 ID，必填
            String freezeBizNo, // 冻结业务单号，可选
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount, // 金额，必须大于 0
            String currency, // 币种，可选
            String reason) { // 原因说明，可选
    }

    public record SettleCreditBody( // 商户结算入账 HTTP 请求体
            @NotBlank String bizNo, // 业务单号，必填
            @NotBlank String merchantId, // 商户 ID，必填
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount, // 结算金额，必须大于 0
            @NotNull @DecimalMin("0.00") BigDecimal platformFee, // 平台手续费，不小于 0
            String currency, // 币种，可选
            String settlementBatchNo) { // 结算批次号，可选
    }
}
