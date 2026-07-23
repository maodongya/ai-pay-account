package com.payment.gateway.route;

import com.payment.gateway.dubbo.AccountDubboClientAdapter;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.MerchantMoneyCommand;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.MoneyCommand;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.OpenAccountCommand;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.PaymentCommand;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.RefundCommand;
import com.payment.gateway.dubbo.AccountDubboClientAdapter.SettleCreditCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1")
public class AccountGatewayController {

    private final AccountDubboClientAdapter client;

    public AccountGatewayController(AccountDubboClientAdapter client) {
        this.client = client;
    }

    @PostMapping("/account/open")
    public Mono<Object> openAccount(@Valid @RequestBody OpenAccountBody body) {
        return client.openAccount(new OpenAccountCommand(
                body.bizNo(),
                body.ownerType(),
                body.ownerId(),
                body.accountType(),
                body.currency(),
                body.businessDimension(),
                body.subAccountDimension()));
    }

    @GetMapping("/account/list")
    public Mono<Object> listAccounts(
            @RequestParam @NotBlank String ownerType,
            @RequestParam @NotBlank String ownerId,
            @RequestParam(required = false) String accountType,
            @RequestParam(required = false) String currency) {
        return client.listAccounts(ownerType, ownerId, accountType, currency);
    }

    @GetMapping("/account/balance")
    public Mono<Object> balance(@RequestParam @NotBlank String accountNo) {
        return client.balance(accountNo);
    }

    @GetMapping("/account/entries")
    public Mono<Object> entries(
            @RequestParam @NotBlank String accountNo,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "100") @Min(1) @Max(500) int limit) {
        return client.entries(accountNo, from, to, cursor, limit);
    }

    @PostMapping("/wallet/recharge")
    public Mono<Object> recharge(@Valid @RequestBody UserMoneyBody body) {
        return client.recharge(new MoneyCommand(body.bizNo(), body.userId(), body.amount(), body.currency()));
    }

    @PostMapping("/wallet/pay")
    public Mono<Object> pay(@Valid @RequestBody PaymentBody body) {
        return client.pay(new PaymentCommand(
                body.bizNo(), body.userId(), body.merchantId(), body.amount(), body.currency()));
    }

    @PostMapping("/wallet/refund")
    public Mono<Object> refund(@Valid @RequestBody RefundBody body) {
        return client.refund(new RefundCommand(
                body.bizNo(),
                body.originalPayBizNo(),
                body.userId(),
                body.merchantId(),
                body.amount(),
                body.currency()));
    }

    @PostMapping("/merchant/settle/credit")
    public Mono<Object> settleCredit(@Valid @RequestBody SettleCreditBody body) {
        return client.creditMerchantSettle(new SettleCreditCommand(
                body.bizNo(),
                body.merchantId(),
                body.amount(),
                body.platformFee(),
                body.currency(),
                body.settlementBatchNo()));
    }

    @PostMapping("/merchant/settle/freeze")
    public Mono<Object> freeze(@Valid @RequestBody MerchantMoneyBody body) {
        return client.freezeForWithdraw(toCommand(body));
    }

    @PostMapping("/merchant/settle/deduct")
    public Mono<Object> deduct(@Valid @RequestBody MerchantMoneyBody body) {
        return client.deductFrozen(toCommand(body));
    }

    @PostMapping("/merchant/settle/unfreeze")
    public Mono<Object> unfreeze(@Valid @RequestBody MerchantMoneyBody body) {
        return client.unfreeze(toCommand(body));
    }

    @PostMapping("/merchant/settle/debit")
    public Mono<Object> debit(@Valid @RequestBody MerchantMoneyBody body) {
        return client.debitMerchantSettle(toCommand(body));
    }

    private MerchantMoneyCommand toCommand(MerchantMoneyBody body) {
        return new MerchantMoneyCommand(
                body.bizNo(),
                body.merchantId(),
                body.freezeBizNo(),
                body.amount(),
                body.currency(),
                body.reason());
    }

    public record OpenAccountBody(
            @NotBlank String bizNo,
            @NotBlank String ownerType,
            @NotBlank String ownerId,
            @NotBlank String accountType,
            String currency,
            String businessDimension,
            String subAccountDimension) {
    }

    public record UserMoneyBody(
            @NotBlank String bizNo,
            @NotBlank String userId,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            String currency) {
    }

    public record PaymentBody(
            @NotBlank String bizNo,
            @NotBlank String userId,
            @NotBlank String merchantId,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            String currency) {
    }

    public record RefundBody(
            @NotBlank String bizNo,
            @NotBlank String originalPayBizNo,
            @NotBlank String userId,
            @NotBlank String merchantId,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            String currency) {
    }

    public record MerchantMoneyBody(
            @NotBlank String bizNo,
            @NotBlank String merchantId,
            String freezeBizNo,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            String currency,
            String reason) {
    }

    public record SettleCreditBody(
            @NotBlank String bizNo,
            @NotBlank String merchantId,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            @NotNull @DecimalMin("0.00") BigDecimal platformFee,
            String currency,
            String settlementBatchNo) {
    }
}
