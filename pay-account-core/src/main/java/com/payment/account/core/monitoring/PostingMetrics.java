package com.payment.account.core.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.Callable;

@Component
public class PostingMetrics {

    private final MeterRegistry registry;

    public PostingMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public <T> T record(String businessType, Callable<T> action) {
        Timer.Sample sample = Timer.start(registry);
        try {
            T result = action.call();
            counter(businessType, "success").increment();
            return result;
        } catch (RuntimeException runtimeException) {
            counter(businessType, "failure").increment();
            throw runtimeException;
        } catch (Exception exception) {
            counter(businessType, "failure").increment();
            throw new IllegalStateException("Posting execution failed", exception);
        } finally {
            sample.stop(Timer.builder("account.posting.duration")
                    .description("End-to-end posting execution duration")
                    .tag("businessType", safeTag(businessType))
                    .publishPercentileHistogram()
                    .minimumExpectedValue(Duration.ofMillis(1))
                    .maximumExpectedValue(Duration.ofSeconds(10))
                    .register(registry));
        }
    }

    public void idempotentHit(String businessType) {
        Counter.builder("account.posting.idempotent")
                .tag("businessType", safeTag(businessType))
                .register(registry)
                .increment();
    }

    public void concurrentConflict(String ledgerCell) {
        Counter.builder("account.balance.concurrent.conflict")
                .tag("ledgerCell", safeTag(ledgerCell))
                .register(registry)
                .increment();
    }

    private Counter counter(String businessType, String result) {
        return Counter.builder("account.posting.total")
                .description("Posting requests by bounded business type and result")
                .tag("businessType", safeTag(businessType))
                .tag("result", result)
                .register(registry);
    }

    private String safeTag(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
