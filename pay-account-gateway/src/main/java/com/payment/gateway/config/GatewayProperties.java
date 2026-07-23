package com.payment.gateway.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("account.gateway")
public record GatewayProperties(
        @NotBlank String environment,
        @NotBlank String apiVersion,
        @Valid Context context,
        @Valid RateLimit rateLimit,
        @Valid Dubbo dubbo) {

    public record Context(
            @NotBlank String defaultTenant,
            @NotBlank String anonymousCaller,
            @Min(1) long requestTimeoutMillis) {
    }

    public record RateLimit(
            boolean enabled,
            @NotBlank String keyPrefix,
            @Min(1) long redisRatePerSecond,
            @Min(1) long redisBurstCapacity,
            @Min(1) long localRatePerSecond,
            @Min(1) long localBurstCapacity,
            Duration redisTimeout,
            Duration localBucketIdleTtl) {
    }

    public record Dubbo(
            @NotBlank String writeGroup,
            @NotBlank String queryGroup,
            @NotBlank String version,
            @Min(1) int writeTimeoutMillis,
            @Min(1) int queryTimeoutMillis) {
    }
}
