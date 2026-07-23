package com.payment.gateway.ratelimit;

import com.payment.gateway.config.GatewayProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class CompositeRateLimiter {

    private final ReactiveStringRedisTemplate redis;
    private final GatewayProperties properties;
    private final DefaultRedisScript<Long> script;
    private final LocalTokenBuckets localBuckets;
    private final Counter redisAllowed;
    private final Counter redisRejected;
    private final Counter localAllowed;
    private final Counter localRejected;
    private final Counter redisErrors;

    public CompositeRateLimiter(
            ReactiveStringRedisTemplate redis,
            GatewayProperties properties,
            MeterRegistry meterRegistry) {
        this.redis = redis;
        this.properties = properties;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("redis/token-bucket.lua"));
        this.script.setResultType(Long.class);
        this.localBuckets = new LocalTokenBuckets(
                properties.rateLimit().localRatePerSecond(),
                properties.rateLimit().localBurstCapacity(),
                properties.rateLimit().localBucketIdleTtl().toMillis(),
                Clock.systemUTC());
        this.redisAllowed = counter(meterRegistry, "redis", "allowed");
        this.redisRejected = counter(meterRegistry, "redis", "rejected");
        this.localAllowed = counter(meterRegistry, "local", "allowed");
        this.localRejected = counter(meterRegistry, "local", "rejected");
        this.redisErrors = Counter.builder("account_gateway_rate_limit_redis_errors_total")
                .description("Redis rate limiter failures that caused local conservative fallback")
                .register(meterRegistry);
    }

    public Mono<Decision> acquire(String key) {
        GatewayProperties.RateLimit config = properties.rateLimit();
        if (!config.enabled()) {
            return Mono.just(new Decision(true, Source.DISABLED));
        }
        long now = System.currentTimeMillis();
        List<String> args = List.of(
                Long.toString(config.redisRatePerSecond()),
                Long.toString(config.redisBurstCapacity()),
                Long.toString(now),
                "1");
        return redis.execute(script, List.of(config.keyPrefix() + key), args)
                .single()
                .map(result -> {
                    boolean allowed = result == 1L;
                    (allowed ? redisAllowed : redisRejected).increment();
                    return new Decision(allowed, Source.REDIS);
                })
                .timeout(config.redisTimeout())
                .onErrorResume(error -> {
                    redisErrors.increment();
                    boolean allowed = localBuckets.tryAcquire(key);
                    (allowed ? localAllowed : localRejected).increment();
                    return Mono.just(new Decision(allowed, Source.LOCAL_FALLBACK));
                });
    }

    private Counter counter(MeterRegistry registry, String source, String decision) {
        return Counter.builder("account_gateway_rate_limit_requests_total")
                .tag("source", source)
                .tag("decision", decision)
                .register(registry);
    }

    public record Decision(boolean allowed, Source source) {
    }

    public enum Source {
        REDIS,
        LOCAL_FALLBACK,
        DISABLED
    }

    static final class LocalTokenBuckets {
        private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
        private final double tokensPerMillis;
        private final long capacity;
        private final long idleTtlMillis;
        private final Clock clock;
        private final AtomicLong operationCount = new AtomicLong();

        LocalTokenBuckets(long ratePerSecond, long capacity, long idleTtlMillis, Clock clock) {
            this.tokensPerMillis = ratePerSecond / 1000.0d;
            this.capacity = capacity;
            this.idleTtlMillis = idleTtlMillis;
            this.clock = clock;
        }

        boolean tryAcquire(String key) {
            long now = clock.millis();
            Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity, now));
            boolean allowed = bucket.tryAcquire(now, capacity, tokensPerMillis);
            if ((operationCount.incrementAndGet() & 1023) == 0) {
                buckets.entrySet().removeIf(entry -> now - entry.getValue().lastSeenMillis() > idleTtlMillis);
            }
            return allowed;
        }
    }

    static final class Bucket {
        private double tokens;
        private long lastRefillMillis;
        private long lastSeenMillis;

        Bucket(long capacity, long now) {
            this.tokens = capacity;
            this.lastRefillMillis = now;
            this.lastSeenMillis = now;
        }

        synchronized boolean tryAcquire(long now, long capacity, double tokensPerMillis) {
            long elapsed = Math.max(0, now - lastRefillMillis);
            tokens = Math.min(capacity, tokens + elapsed * tokensPerMillis);
            lastRefillMillis = now;
            lastSeenMillis = now;
            if (tokens < 1.0d) {
                return false;
            }
            tokens -= 1.0d;
            return true;
        }

        synchronized long lastSeenMillis() {
            return lastSeenMillis;
        }
    }
}
