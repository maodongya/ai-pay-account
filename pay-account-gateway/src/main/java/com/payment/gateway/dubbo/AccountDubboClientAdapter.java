package com.payment.gateway.dubbo;

import com.payment.account.api.command.AccountCommands;
import com.payment.account.api.command.PostingCommands;
import com.payment.account.api.command.WriteContext;
import com.payment.account.api.dubbo.AccountDubboService;
import com.payment.account.api.dubbo.AccountQueryDubboService;
import com.payment.account.api.dubbo.PostingDubboService;
import com.payment.account.api.query.AccountQueries;
import com.payment.account.common.enums.AccountType;
import com.payment.account.common.enums.BizType;
import com.payment.account.common.enums.OwnerType;
import com.payment.gateway.config.GatewayProperties;
import com.payment.gateway.filter.RequestContextGlobalFilter;
import org.apache.dubbo.config.annotation.DubboReference;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

/**
 * The only class coupled to pay-account-api. Keep contract adaptation here when
 * the independently delivered API module changes its service or DTO names.
 */
@Component
public class AccountDubboClientAdapter {

    @DubboReference(
            group = "${account.gateway.dubbo.query-group}",
            version = "${account.gateway.dubbo.version}",
            async = true,
            retries = 0,
            check = false)
    private AccountDubboService accountService;

    @DubboReference(
            group = "${account.gateway.dubbo.query-group}",
            version = "${account.gateway.dubbo.version}",
            async = true,
            retries = 0,
            check = false)
    private AccountQueryDubboService accountQueryService;

    @DubboReference(
            group = "${account.gateway.dubbo.write-group}",
            version = "${account.gateway.dubbo.version}",
            async = true,
            retries = 0,
            check = false)
    private PostingDubboService postingService;

    private final GatewayProperties properties;

    public AccountDubboClientAdapter(GatewayProperties properties) {
        this.properties = properties;
    }

    public Mono<Object> openAccount(OpenAccountCommand command) {
        return invokeWrite(context -> accountService.openAccount(new AccountCommands.OpenAccountCommand(
                writeContext(context, command.bizNo(), BizType.ACCOUNT_OPEN),
                parseOwnerType(command.ownerType()),
                command.ownerId(),
                parseAccountType(command.accountType()),
                currency(command.currency()),
                command.businessDimension(),
                command.subAccountDimension())));
    }

    public Mono<Object> listAccounts(
            String ownerType, String ownerId, String accountType, String currency) {
        return invokeQuery(context -> accountService.listAccounts(new AccountQueries.AccountsByOwnerQuery(
                context.tenantId(),
                parseOwnerType(ownerType),
                ownerId,
                accountType == null ? null : parseAccountType(accountType),
                currency)));
    }

    public Mono<Object> balance(String accountNo) {
        return invokeQuery(context -> accountQueryService.getBalance(new AccountQueries.BalanceQuery(
                context.tenantId(),
                accountNo,
                null,
                AccountQueries.Consistency.STRONG)));
    }

    public Mono<Object> entries(
            String accountNo, Instant from, Instant to, String cursor, int limit) {
        return invokeQuery(context -> accountQueryService.listEntries(new AccountQueries.AccountEntriesQuery(
                context.tenantId(), accountNo, from, to, cursor, limit)));
    }

    public Mono<Object> recharge(MoneyCommand command) {
        return invokeWrite(context -> postingService.recharge(new PostingCommands.RechargeCommand(
                writeContext(context, command.bizNo(), BizType.RECHARGE),
                command.userId(),
                amount(command.amount(), command.currency()))));
    }

    public Mono<Object> pay(PaymentCommand command) {
        return invokeWrite(context -> postingService.pay(new PostingCommands.PayCommand(
                writeContext(context, command.bizNo(), BizType.PAY),
                command.userId(),
                command.merchantId(),
                amount(command.amount(), command.currency()))));
    }

    public Mono<Object> refund(RefundCommand command) {
        return invokeWrite(context -> postingService.refund(new PostingCommands.RefundCommand(
                writeContext(context, command.bizNo(), BizType.REFUND),
                command.originalPayBizNo(),
                command.userId(),
                command.merchantId(),
                amount(command.amount(), command.currency()))));
    }

    public Mono<Object> creditMerchantSettle(SettleCreditCommand command) {
        return invokeWrite(context -> postingService.settleMerchant(new PostingCommands.MerchantSettleCommand(
                writeContext(context, command.bizNo(), BizType.SETTLE_CREDIT),
                command.merchantId(),
                amount(command.amount(), command.currency()),
                new PostingCommands.NonNegativeAmount(command.platformFee(), currency(command.currency())),
                command.settlementBatchNo())));
    }

    public Mono<Object> freezeForWithdraw(MerchantMoneyCommand command) {
        return invokeWrite(context -> postingService.freezeMerchantFunds(new PostingCommands.MerchantFreezeCommand(
                writeContext(context, command.bizNo(), BizType.SETTLE_FREEZE),
                command.merchantId(),
                command.freezeBizNo(),
                amount(command.amount(), command.currency()))));
    }

    public Mono<Object> deductFrozen(MerchantMoneyCommand command) {
        return invokeWrite(context -> postingService.deductMerchantFrozenFunds(
                new PostingCommands.MerchantDeductCommand(
                        writeContext(context, command.bizNo(), BizType.SETTLE_DEDUCT),
                        command.merchantId(),
                        command.freezeBizNo(),
                        amount(command.amount(), command.currency()))));
    }

    public Mono<Object> unfreeze(MerchantMoneyCommand command) {
        return invokeWrite(context -> postingService.unfreezeMerchantFunds(
                new PostingCommands.MerchantUnfreezeCommand(
                        writeContext(context, command.bizNo(), BizType.SETTLE_UNFREEZE),
                        command.merchantId(),
                        command.freezeBizNo(),
                        amount(command.amount(), command.currency()))));
    }

    public Mono<Object> debitMerchantSettle(MerchantMoneyCommand command) {
        return invokeWrite(context -> postingService.debitMerchantSettlement(
                new PostingCommands.MerchantDebitCommand(
                        writeContext(context, command.bizNo(), BizType.SETTLE_DEBIT),
                        command.merchantId(),
                        amount(command.amount(), command.currency()),
                        command.reason())));
    }

    private <T> Mono<Object> invokeWrite(ContextualCall<T> invocation) {
        return invoke(invocation, true, properties.dubbo().writeTimeoutMillis()).cast(Object.class);
    }

    private <T> Mono<Object> invokeQuery(ContextualCall<T> invocation) {
        return invoke(invocation, false, properties.dubbo().queryTimeoutMillis()).cast(Object.class);
    }

    private <T> Mono<T> invoke(ContextualCall<T> invocation, boolean write, int timeoutMillis) {
        return Mono.deferContextual(contextView -> {
            RequestContextGlobalFilter.RequestContext context =
                    contextView.get(RequestContextGlobalFilter.REACTOR_CONTEXT_KEY);
            setAttachments(context);
            CompletableFuture<T> future;
            try {
                future = RpcContext.getServiceContext().asyncCall(() -> invocation.call(context));
            } catch (Throwable error) {
                return Mono.error(mapException(error, write));
            } finally {
                RpcContext.getClientAttachment().clearAttachments();
            }
            return Mono.fromFuture(future)
                    .timeout(Duration.ofMillis(Math.min(timeoutMillis, Math.max(1, context.remainingMillis()))))
                    .onErrorMap(error -> mapException(error, write));
        });
    }

    private void setAttachments(RequestContextGlobalFilter.RequestContext context) {
        RpcContext.getClientAttachment()
                .setAttachment("traceId", context.traceId())
                .setAttachment("requestId", context.requestId())
                .setAttachment("tenantId", context.tenantId())
                .setAttachment("callerId", context.callerId())
                .setAttachment("apiVersion", context.apiVersion())
                .setAttachment("clientIpDigest", context.clientIpDigest())
                .setAttachment("receivedAtMillis", Long.toString(context.receivedAtMillis()))
                .setAttachment("remainingTimeoutMillis", Long.toString(context.remainingMillis()));
    }

    private RuntimeException mapException(Throwable error, boolean write) {
        Throwable cause = unwrap(error);
        if (cause instanceof GatewayRpcException mapped) {
            return mapped;
        }
        if (cause instanceof IllegalArgumentException) {
            return new GatewayRpcException(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", false, cause.getMessage(), cause);
        }
        if (write && (cause instanceof TimeoutException || cause instanceof RpcException)) {
            return new GatewayRpcException(
                    HttpStatus.ACCEPTED,
                    "PROCESSING_UNKNOWN",
                    true,
                    "The provider outcome is unknown; retry only with the original idempotency key",
                    cause);
        }
        if (cause instanceof TimeoutException || cause instanceof RpcException) {
            return new GatewayRpcException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "PROVIDER_UNAVAILABLE",
                    true,
                    "Accounting query provider is unavailable",
                    cause);
        }
        return new GatewayRpcException(
                HttpStatus.INTERNAL_SERVER_ERROR, "GATEWAY_ERROR", false, "Gateway invocation failed", cause);
    }

    private Throwable unwrap(Throwable error) {
        Throwable current = error;
        while ((current instanceof java.util.concurrent.CompletionException
                || current instanceof java.util.concurrent.ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private OwnerType parseOwnerType(String value) {
        try {
            return OwnerType.valueOf(value.toUpperCase());
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("Unsupported ownerType: " + value, error);
        }
    }

    private AccountType parseAccountType(String value) {
        try {
            return AccountType.valueOf(value.toUpperCase());
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("Unsupported accountType: " + value, error);
        }
    }

    private WriteContext writeContext(
            RequestContextGlobalFilter.RequestContext context, String bizNo, BizType bizType) {
        return new WriteContext(
                context.tenantId(),
                context.callerId(),
                context.requestId(),
                bizNo,
                bizType,
                Instant.ofEpochMilli(context.receivedAtMillis()));
    }

    private PostingCommands.Amount amount(BigDecimal value, String currency) {
        return new PostingCommands.Amount(value, currency(currency));
    }

    private String currency(String value) {
        return value == null || value.isBlank() ? "CNY" : value.toUpperCase();
    }

    @FunctionalInterface
    private interface ContextualCall<T> {
        T call(RequestContextGlobalFilter.RequestContext context) throws Exception;
    }

    public record OpenAccountCommand(
            String bizNo,
            String ownerType,
            String ownerId,
            String accountType,
            String currency,
            String businessDimension,
            String subAccountDimension) {
    }

    public record MoneyCommand(String bizNo, String userId, BigDecimal amount, String currency) {
    }

    public record PaymentCommand(
            String bizNo, String userId, String merchantId, BigDecimal amount, String currency) {
    }

    public record RefundCommand(
            String bizNo,
            String originalPayBizNo,
            String userId,
            String merchantId,
            BigDecimal amount,
            String currency) {
    }

    public record MerchantMoneyCommand(
            String bizNo,
            String merchantId,
            String freezeBizNo,
            BigDecimal amount,
            String currency,
            String reason) {
    }

    public record SettleCreditCommand(
            String bizNo,
            String merchantId,
            BigDecimal amount,
            BigDecimal platformFee,
            String currency,
            String settlementBatchNo) {
    }

    public static final class GatewayRpcException extends RuntimeException {
        private final HttpStatus status;
        private final String code;
        private final boolean retryable;

        public GatewayRpcException(
                HttpStatus status, String code, boolean retryable, String message, Throwable cause) {
            super(message, cause);
            this.status = status;
            this.code = code;
            this.retryable = retryable;
        }

        public HttpStatus status() {
            return status;
        }

        public String code() {
            return code;
        }

        public boolean retryable() {
            return retryable;
        }
    }
}
