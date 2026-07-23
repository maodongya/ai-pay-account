package com.payment.gateway.dubbo;

import com.payment.account.api.dto.OpenAccountRequest;
import com.payment.account.api.service.AccountService;
import com.payment.account.api.service.AccountTxnService;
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
    private AccountService accountService;

    @DubboReference(
            group = "${account.gateway.dubbo.write-group}",
            version = "${account.gateway.dubbo.version}",
            async = true,
            retries = 0,
            check = false)
    private AccountTxnService transactionService;

    private final GatewayProperties properties;

    public AccountDubboClientAdapter(GatewayProperties properties) {
        this.properties = properties;
    }

    public Mono<Object> openAccount(OpenAccountCommand command) {
        return invokeWrite(() -> {
            OpenAccountRequest request = new OpenAccountRequest();
            request.setOwnerId(command.ownerId());
            request.setOwnerType(parseOwnerType(command.ownerType()));
            request.setOwnerName(command.ownerName());
            request.setCurrency(command.currency());
            return accountService.openAccount(request);
        });
    }

    public Mono<Object> listAccounts(String ownerType, Long ownerId) {
        return invokeQuery(() -> accountService.listAccounts(parseOwnerType(ownerType), ownerId));
    }

    public Mono<Object> balance(String accountNo) {
        return invokeQuery(() -> accountService.getBalance(accountNo));
    }

    public Mono<Object> entries(String accountNo, int limit) {
        return invokeQuery(() -> accountService.listEntries(accountNo, limit));
    }

    public Mono<Object> recharge(MoneyCommand command) {
        return invokeWrite(() -> transactionService.recharge(command.bizNo(), command.userId(), command.amount()));
    }

    public Mono<Object> pay(PaymentCommand command) {
        return invokeWrite(() -> transactionService.pay(
                command.bizNo(), command.userId(), command.merchantId(), command.amount()));
    }

    public Mono<Object> refund(PaymentCommand command) {
        return invokeWrite(() -> transactionService.refund(
                command.bizNo(), command.userId(), command.merchantId(), command.amount()));
    }

    public Mono<Object> creditMerchantSettle(SettleCreditCommand command) {
        return invokeWrite(() -> transactionService.creditMerchantSettle(
                command.bizNo(), command.merchantId(), command.amount(), command.platformFee()));
    }

    public Mono<Object> freezeForWithdraw(MerchantMoneyCommand command) {
        return invokeWrite(() -> transactionService.freezeForWithdraw(
                command.bizNo(), command.merchantId(), command.amount()));
    }

    public Mono<Object> deductFrozen(MerchantMoneyCommand command) {
        return invokeWrite(() -> transactionService.deductFrozen(
                command.bizNo(), command.merchantId(), command.amount()));
    }

    public Mono<Object> unfreeze(MerchantMoneyCommand command) {
        return invokeWrite(() -> transactionService.unfreeze(
                command.bizNo(), command.merchantId(), command.amount()));
    }

    public Mono<Object> debitMerchantSettle(MerchantMoneyCommand command) {
        return invokeWrite(() -> transactionService.debitMerchantSettle(
                command.bizNo(), command.merchantId(), command.amount()));
    }

    private <T> Mono<Object> invokeWrite(Callable<T> invocation) {
        return invoke(invocation, true, properties.dubbo().writeTimeoutMillis()).cast(Object.class);
    }

    private <T> Mono<Object> invokeQuery(Callable<T> invocation) {
        return invoke(invocation, false, properties.dubbo().queryTimeoutMillis()).cast(Object.class);
    }

    private <T> Mono<T> invoke(Callable<T> invocation, boolean write, int timeoutMillis) {
        return Mono.deferContextual(contextView -> {
            RequestContextGlobalFilter.RequestContext context =
                    contextView.get(RequestContextGlobalFilter.REACTOR_CONTEXT_KEY);
            setAttachments(context);
            CompletableFuture<T> future;
            try {
                future = RpcContext.getServiceContext().asyncCall(invocation);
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

    public record OpenAccountCommand(Long ownerId, String ownerType, String ownerName, String currency) {
    }

    public record MoneyCommand(String bizNo, Long userId, BigDecimal amount) {
    }

    public record PaymentCommand(String bizNo, Long userId, Long merchantId, BigDecimal amount) {
    }

    public record MerchantMoneyCommand(String bizNo, Long merchantId, BigDecimal amount) {
    }

    public record SettleCreditCommand(
            String bizNo, Long merchantId, BigDecimal amount, BigDecimal platformFee) {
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
