package com.payment.gateway.dubbo; // 声明当前类所属的包名

import com.payment.account.api.command.AccountCommands; // 导入账户写操作命令 DTO
import com.payment.account.api.command.PostingCommands; // 导入记账写操作命令 DTO
import com.payment.account.api.command.WriteContext; // 导入写操作上下文 DTO
import com.payment.account.api.dubbo.AccountDubboService; // 导入账户 Dubbo 服务接口
import com.payment.account.api.dubbo.AccountQueryDubboService; // 导入账户查询 Dubbo 服务接口
import com.payment.account.api.dubbo.PostingDubboService; // 导入记账 Dubbo 服务接口
import com.payment.account.api.query.AccountQueries; // 导入账户查询 DTO
import com.payment.account.common.enums.AccountType; // 导入账户类型枚举
import com.payment.account.common.enums.BizType; // 导入业务类型枚举
import com.payment.account.common.enums.OwnerType; // 导入所有者类型枚举
import com.payment.gateway.config.GatewayProperties; // 导入网关配置属性
import com.payment.gateway.filter.RequestContextGlobalFilter; // 导入请求上下文过滤器
import org.apache.dubbo.config.annotation.DubboReference; // 导入 Dubbo 服务引用注解
import org.apache.dubbo.rpc.RpcContext; // 导入 Dubbo RPC 上下文
import org.apache.dubbo.rpc.RpcException; // 导入 Dubbo RPC 异常
import org.springframework.http.HttpStatus; // 导入 HTTP 状态码枚举
import org.springframework.stereotype.Component; // 导入 Spring 组件注解
import reactor.core.publisher.Mono; // 导入 Reactor 响应式单值类型

import java.math.BigDecimal; // 导入高精度金额类型
import java.time.Duration; // 导入时间间隔类型
import java.time.Instant; // 导入时间点类型
import java.util.concurrent.Callable; // 导入可调用接口（未直接使用，保留 import）
import java.util.concurrent.CompletableFuture; // 导入异步 CompletableFuture
import java.util.concurrent.TimeoutException; // 导入超时异常

/**
 * The only class coupled to pay-account-api. Keep contract adaptation here when // 唯一与 pay-account-api 耦合的类
 * the independently delivered API module changes its service or DTO names. // API 模块变更时在此适配契约
 */
@Component // 注册为 Spring 组件，供控制器注入
public class AccountDubboClientAdapter { // HTTP 到 Dubbo 的账务服务适配器

    @DubboReference( // 引用账户服务（查询分组，异步调用）
            group = "${account.gateway.dubbo.query-group}", // 从配置读取查询服务分组
            version = "${account.gateway.dubbo.version}", // 从配置读取服务版本
            async = true, // 启用异步调用，配合 CompletableFuture
            retries = 0, // 禁用自动重试，由网关幂等策略控制
            check = false) // 启动时不检查提供者是否在线
    private AccountDubboService accountService; // 账户 Dubbo 服务代理

    @DubboReference( // 引用账户查询服务（查询分组，异步调用）
            group = "${account.gateway.dubbo.query-group}", // 从配置读取查询服务分组
            version = "${account.gateway.dubbo.version}", // 从配置读取服务版本
            async = true, // 启用异步调用
            retries = 0, // 禁用自动重试
            check = false) // 启动时不检查提供者
    private AccountQueryDubboService accountQueryService; // 账户查询 Dubbo 服务代理

    @DubboReference( // 引用记账服务（写分组，异步调用）
            group = "${account.gateway.dubbo.write-group}", // 从配置读取写服务分组
            version = "${account.gateway.dubbo.version}", // 从配置读取服务版本
            async = true, // 启用异步调用
            retries = 0, // 禁用自动重试
            check = false) // 启动时不检查提供者
    private PostingDubboService postingService; // 记账 Dubbo 服务代理

    private final GatewayProperties properties; // 网关配置，含 Dubbo 超时等参数

    public AccountDubboClientAdapter(GatewayProperties properties) { // 构造器注入配置
        this.properties = properties; // 保存配置引用
    }

    public Mono<Object> openAccount(OpenAccountCommand command) { // 开户：转发到账户服务
        return invokeWrite(context -> accountService.openAccount(new AccountCommands.OpenAccountCommand( // 写操作调用并构造 API 命令
                writeContext(context, command.bizNo(), BizType.ACCOUNT_OPEN), // 写上下文与开户业务类型
                parseOwnerType(command.ownerType()), // 解析所有者类型枚举
                command.ownerId(), // 所有者 ID
                parseAccountType(command.accountType()), // 解析账户类型枚举
                currency(command.currency()), // 规范化币种
                command.businessDimension(), // 业务维度
                command.subAccountDimension()))); // 子账户维度
    }

    public Mono<Object> listAccounts( // 按所有者条件查询账户列表
            String ownerType, String ownerId, String accountType, String currency) { // 查询参数
        return invokeQuery(context -> accountService.listAccounts(new AccountQueries.AccountsByOwnerQuery( // 查询操作调用
                context.tenantId(), // 租户 ID
                parseOwnerType(ownerType), // 所有者类型
                ownerId, // 所有者 ID
                accountType == null ? null : parseAccountType(accountType), // 可选账户类型
                currency))); // 可选币种
    }

    public Mono<Object> balance(String accountNo) { // 强一致余额查询
        return invokeQuery(context -> accountQueryService.getBalance(new AccountQueries.BalanceQuery( // 查询操作调用
                context.tenantId(), // 租户 ID
                accountNo, // 账号
                null, // 子账户维度，默认 null
                AccountQueries.Consistency.STRONG))); // 强一致读
    }

    public Mono<Object> entries( // 分页查询账户流水
            String accountNo, Instant from, Instant to, String cursor, int limit) { // 查询参数
        return invokeQuery(context -> accountQueryService.listEntries(new AccountQueries.AccountEntriesQuery( // 查询操作调用
                context.tenantId(), accountNo, from, to, cursor, limit))); // 构造流水查询 DTO
    }

    public Mono<Object> recharge(MoneyCommand command) { // 用户充值
        return invokeWrite(context -> postingService.recharge(new PostingCommands.RechargeCommand( // 写操作调用
                writeContext(context, command.bizNo(), BizType.RECHARGE), // 写上下文与充值业务类型
                command.userId(), // 用户 ID
                amount(command.amount(), command.currency())))); // 金额与币种
    }

    public Mono<Object> pay(PaymentCommand command) { // 用户支付
        return invokeWrite(context -> postingService.pay(new PostingCommands.PayCommand( // 写操作调用
                writeContext(context, command.bizNo(), BizType.PAY), // 写上下文与支付业务类型
                command.userId(), // 用户 ID
                command.merchantId(), // 商户 ID
                amount(command.amount(), command.currency())))); // 金额与币种
    }

    public Mono<Object> refund(RefundCommand command) { // 用户退款
        return invokeWrite(context -> postingService.refund(new PostingCommands.RefundCommand( // 写操作调用
                writeContext(context, command.bizNo(), BizType.REFUND), // 写上下文与退款业务类型
                command.originalPayBizNo(), // 原支付业务单号
                command.userId(), // 用户 ID
                command.merchantId(), // 商户 ID
                amount(command.amount(), command.currency())))); // 退款金额与币种
    }

    public Mono<Object> creditMerchantSettle(SettleCreditCommand command) { // 商户结算入账
        return invokeWrite(context -> postingService.settleMerchant(new PostingCommands.MerchantSettleCommand( // 写操作调用
                writeContext(context, command.bizNo(), BizType.SETTLE_CREDIT), // 写上下文与结算入账业务类型
                command.merchantId(), // 商户 ID
                amount(command.amount(), command.currency()), // 结算金额
                new PostingCommands.NonNegativeAmount(command.platformFee(), currency(command.currency())), // 平台手续费（非负）
                command.settlementBatchNo()))); // 结算批次号
    }

    public Mono<Object> freezeForWithdraw(MerchantMoneyCommand command) { // 商户提现冻结
        return invokeWrite(context -> postingService.freezeMerchantFunds(new PostingCommands.MerchantFreezeCommand( // 写操作调用
                writeContext(context, command.bizNo(), BizType.SETTLE_FREEZE), // 写上下文与冻结业务类型
                command.merchantId(), // 商户 ID
                command.freezeBizNo(), // 冻结业务单号
                amount(command.amount(), command.currency())))); // 冻结金额
    }

    public Mono<Object> deductFrozen(MerchantMoneyCommand command) { // 扣减已冻结资金
        return invokeWrite(context -> postingService.deductMerchantFrozenFunds( // 写操作调用
                new PostingCommands.MerchantDeductCommand( // 构造扣减命令
                        writeContext(context, command.bizNo(), BizType.SETTLE_DEDUCT), // 写上下文与扣减业务类型
                        command.merchantId(), // 商户 ID
                        command.freezeBizNo(), // 关联冻结单号
                        amount(command.amount(), command.currency())))); // 扣减金额
    }

    public Mono<Object> unfreeze(MerchantMoneyCommand command) { // 解冻商户资金
        return invokeWrite(context -> postingService.unfreezeMerchantFunds( // 写操作调用
                new PostingCommands.MerchantUnfreezeCommand( // 构造解冻命令
                        writeContext(context, command.bizNo(), BizType.SETTLE_UNFREEZE), // 写上下文与解冻业务类型
                        command.merchantId(), // 商户 ID
                        command.freezeBizNo(), // 关联冻结单号
                        amount(command.amount(), command.currency())))); // 解冻金额
    }

    public Mono<Object> debitMerchantSettle(MerchantMoneyCommand command) { // 商户结算扣款
        return invokeWrite(context -> postingService.debitMerchantSettlement( // 写操作调用
                new PostingCommands.MerchantDebitCommand( // 构造扣款命令
                        writeContext(context, command.bizNo(), BizType.SETTLE_DEBIT), // 写上下文与扣款业务类型
                        command.merchantId(), // 商户 ID
                        amount(command.amount(), command.currency()), // 扣款金额
                        command.reason()))); // 扣款原因
    }

    private <T> Mono<Object> invokeWrite(ContextualCall<T> invocation) { // 写操作统一调用入口
        return invoke(invocation, true, properties.dubbo().writeTimeoutMillis()).cast(Object.class); // 使用写超时并转为 Object
    }

    private <T> Mono<Object> invokeQuery(ContextualCall<T> invocation) { // 查询操作统一调用入口
        return invoke(invocation, false, properties.dubbo().queryTimeoutMillis()).cast(Object.class); // 使用查询超时并转为 Object
    }

    private <T> Mono<T> invoke(ContextualCall<T> invocation, boolean write, int timeoutMillis) { // 核心 Dubbo 异步调用逻辑
        return Mono.deferContextual(contextView -> { // 延迟读取 Reactor 上下文
            RequestContextGlobalFilter.RequestContext context = // 获取请求上下文
                    contextView.get(RequestContextGlobalFilter.REACTOR_CONTEXT_KEY);
            setAttachments(context); // 将上下文写入 Dubbo RpcContext 附件
            CompletableFuture<T> future; // 异步调用结果 Future
            try {
                future = RpcContext.getServiceContext().asyncCall(() -> invocation.call(context)); // 发起 Dubbo 异步调用
            } catch (Throwable error) { // 同步阶段异常（如序列化失败）
                return Mono.error(mapException(error, write)); // 映射为网关 RPC 异常
            } finally {
                RpcContext.getClientAttachment().clearAttachments(); // 清理客户端附件，防止线程污染
            }
            return Mono.fromFuture(future) // 将 CompletableFuture 转为 Mono
                    .timeout(Duration.ofMillis(Math.min(timeoutMillis, Math.max(1, context.remainingMillis())))) // 取配置超时与剩余截止时间较小值
                    .onErrorMap(error -> mapException(error, write)); // 异步阶段异常统一映射
        });
    }

    private void setAttachments(RequestContextGlobalFilter.RequestContext context) { // 设置 Dubbo 隐式传参附件
        RpcContext.getClientAttachment() // 获取客户端 RpcContext 附件
                .setAttachment("traceId", context.traceId()) // 传递链路追踪 ID
                .setAttachment("requestId", context.requestId()) // 传递请求 ID
                .setAttachment("tenantId", context.tenantId()) // 传递租户 ID
                .setAttachment("callerId", context.callerId()) // 传递调用方 ID
                .setAttachment("apiVersion", context.apiVersion()) // 传递 API 版本
                .setAttachment("clientIpDigest", context.clientIpDigest()) // 传递客户端 IP 摘要
                .setAttachment("receivedAtMillis", Long.toString(context.receivedAtMillis())) // 传递请求到达时间
                .setAttachment("remainingTimeoutMillis", Long.toString(context.remainingMillis())); // 传递剩余超时毫秒数
    }

    private RuntimeException mapException(Throwable error, boolean write) { // 将底层异常映射为 GatewayRpcException
        Throwable cause = unwrap(error); // 解包 CompletionException/ExecutionException
        if (cause instanceof GatewayRpcException mapped) { // 已是网关 RPC 异常
            return mapped; // 直接返回
        }
        if (cause instanceof IllegalArgumentException) { // 参数非法
            return new GatewayRpcException(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", false, cause.getMessage(), cause); // 400 不可重试
        }
        if (write && (cause instanceof TimeoutException || cause instanceof RpcException)) { // 写操作超时或 RPC 失败
            return new GatewayRpcException( // 202 处理结果未知，需幂等重试
                    HttpStatus.ACCEPTED,
                    "PROCESSING_UNKNOWN",
                    true,
                    "The provider outcome is unknown; retry only with the original idempotency key",
                    cause);
        }
        if (cause instanceof TimeoutException || cause instanceof RpcException) { // 查询操作超时或 RPC 失败
            return new GatewayRpcException( // 503 提供者不可用
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROVIDER_UNAVAILABLE",
                    true,
                    "Accounting query provider is unavailable",
                    cause);
        }
        return new GatewayRpcException( // 其他未知异常
                HttpStatus.INTERNAL_SERVER_ERROR, "GATEWAY_ERROR", false, "Gateway invocation failed", cause); // 500 不可重试
    }

    private Throwable unwrap(Throwable error) { // 递归解包异步包装异常
        Throwable current = error; // 当前异常
        while ((current instanceof java.util.concurrent.CompletionException // 是否为 CompletionException
                || current instanceof java.util.concurrent.ExecutionException) // 或 ExecutionException
                && current.getCause() != null) { // 且存在根因
            current = current.getCause(); // 继续向下解包
        }
        return current; // 返回最内层根因
    }

    private OwnerType parseOwnerType(String value) { // 将字符串解析为 OwnerType 枚举
        try {
            return OwnerType.valueOf(value.toUpperCase()); // 忽略大小写解析
        } catch (RuntimeException error) { // 非法枚举值
            throw new IllegalArgumentException("Unsupported ownerType: " + value, error); // 抛出参数异常
        }
    }

    private AccountType parseAccountType(String value) { // 将字符串解析为 AccountType 枚举
        try {
            return AccountType.valueOf(value.toUpperCase()); // 忽略大小写解析
        } catch (RuntimeException error) { // 非法枚举值
            throw new IllegalArgumentException("Unsupported accountType: " + value, error); // 抛出参数异常
        }
    }

    private WriteContext writeContext( // 从网关请求上下文构造 API 写上下文
            RequestContextGlobalFilter.RequestContext context, String bizNo, BizType bizType) { // 参数：上下文、业务单号、业务类型
        return new WriteContext( // 构造 WriteContext DTO
                context.tenantId(), // 租户 ID
                context.callerId(), // 调用方 ID
                context.requestId(), // 请求 ID（兼作幂等键来源）
                bizNo, // 业务单号
                bizType, // 业务类型枚举
                Instant.ofEpochMilli(context.receivedAtMillis())); // 请求到达时间点
    }

    private PostingCommands.Amount amount(BigDecimal value, String currency) { // 构造 API 金额 DTO
        return new PostingCommands.Amount(value, currency(currency)); // 金额值与规范化币种
    }

    private String currency(String value) { // 规范化币种代码
        return value == null || value.isBlank() ? "CNY" : value.toUpperCase(); // 空则默认 CNY，否则转大写
    }

    @FunctionalInterface
    private interface ContextualCall<T> { // 带请求上下文的 Dubbo 调用函数式接口
        T call(RequestContextGlobalFilter.RequestContext context) throws Exception; // 执行调用并返回结果
    }

    public record OpenAccountCommand( // 开户内部命令 DTO
            String bizNo, // 业务单号
            String ownerType, // 所有者类型
            String ownerId, // 所有者 ID
            String accountType, // 账户类型
            String currency, // 币种
            String businessDimension, // 业务维度
            String subAccountDimension) { // 子账户维度
    }

    public record MoneyCommand(String bizNo, String userId, BigDecimal amount, String currency) { // 用户资金命令（充值）
    }

    public record PaymentCommand( // 支付命令
            String bizNo, String userId, String merchantId, BigDecimal amount, String currency) { // 业务单号、用户、商户、金额、币种
    }

    public record RefundCommand( // 退款命令
            String bizNo, // 退款业务单号
            String originalPayBizNo, // 原支付业务单号
            String userId, // 用户 ID
            String merchantId, // 商户 ID
            BigDecimal amount, // 退款金额
            String currency) { // 币种
    }

    public record MerchantMoneyCommand( // 商户资金命令（冻结/扣款/解冻/扣款结算）
            String bizNo, // 业务单号
            String merchantId, // 商户 ID
            String freezeBizNo, // 冻结业务单号
            BigDecimal amount, // 金额
            String currency, // 币种
            String reason) { // 原因说明
    }

    public record SettleCreditCommand( // 商户结算入账命令
            String bizNo, // 业务单号
            String merchantId, // 商户 ID
            BigDecimal amount, // 结算金额
            BigDecimal platformFee, // 平台手续费
            String currency, // 币种
            String settlementBatchNo) { // 结算批次号
    }

    public static final class GatewayRpcException extends RuntimeException { // 网关 RPC 调用异常，携带 HTTP 状态与错误码
        private final HttpStatus status; // HTTP 响应状态码
        private final String code; // 业务错误码
        private final boolean retryable; // 是否建议客户端重试

        public GatewayRpcException( // 构造网关 RPC 异常
                HttpStatus status, String code, boolean retryable, String message, Throwable cause) { // 全参构造
            super(message, cause); // 设置异常消息与根因
            this.status = status; // 保存 HTTP 状态
            this.code = code; // 保存错误码
            this.retryable = retryable; // 保存可重试标志
        }

        public HttpStatus status() { // 获取 HTTP 状态码
            return status; // 返回状态
        }

        public String code() { // 获取业务错误码
            return code; // 返回错误码
        }

        public boolean retryable() { // 获取是否可重试
            return retryable; // 返回可重试标志
        }
    }
}
