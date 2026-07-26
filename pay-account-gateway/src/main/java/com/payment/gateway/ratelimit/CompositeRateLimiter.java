package com.payment.gateway.ratelimit; // 声明当前类所属的包名

import com.payment.gateway.config.GatewayProperties; // 导入网关配置属性
import io.micrometer.core.instrument.Counter; // 导入 Micrometer 计数器
import io.micrometer.core.instrument.MeterRegistry; // 导入 Micrometer 指标注册表
import org.springframework.core.io.ClassPathResource; // 导入类路径资源加载器
import org.springframework.data.redis.core.ReactiveStringRedisTemplate; // 导入响应式 Redis 字符串模板
import org.springframework.data.redis.core.script.DefaultRedisScript; // 导入 Redis Lua 脚本执行器
import org.springframework.stereotype.Component; // 导入 Spring 组件注解
import reactor.core.publisher.Mono; // 导入 Reactor 响应式单值类型

import java.time.Clock; // 导入时钟抽象
import java.util.List; // 导入列表接口
import java.util.Map; // 导入 Map 接口
import java.util.concurrent.ConcurrentHashMap; // 导入线程安全哈希 Map
import java.util.concurrent.atomic.AtomicLong; // 导入原子长整型计数器

@Component // 注册为 Spring 组件，供限流过滤器使用
public class CompositeRateLimiter { // Redis 令牌桶限流器，Redis 失败时本地保守降级

    private final ReactiveStringRedisTemplate redis; // 响应式 Redis 客户端
    private final GatewayProperties properties; // 网关配置属性
    private final DefaultRedisScript<Long> script; // 令牌桶 Lua 脚本执行器
    private final LocalTokenBuckets localBuckets; // 本地令牌桶，Redis 异常时使用
    private final Counter redisAllowed; // Redis 限流放行计数
    private final Counter redisRejected; // Redis 限流拒绝计数
    private final Counter localAllowed; // 本地降级限流放行计数
    private final Counter localRejected; // 本地降级限流拒绝计数
    private final Counter redisErrors; // Redis 限流执行失败计数

    public CompositeRateLimiter( // 构造器初始化 Redis 脚本、本地桶与指标
            ReactiveStringRedisTemplate redis, // 响应式 Redis 模板
            GatewayProperties properties, // 网关配置
            MeterRegistry meterRegistry) { // Micrometer 指标注册表
        this.redis = redis; // 保存 Redis 模板引用
        this.properties = properties; // 保存配置引用
        this.script = new DefaultRedisScript<>(); // 创建 Lua 脚本执行器
        this.script.setLocation(new ClassPathResource("redis/token-bucket.lua")); // 加载类路径下的令牌桶脚本
        this.script.setResultType(Long.class); // 脚本返回 Long 类型（1=放行，0=拒绝）
        this.localBuckets = new LocalTokenBuckets( // 初始化本地令牌桶
                properties.rateLimit().localRatePerSecond(), // 本地每秒补充速率
                properties.rateLimit().localBurstCapacity(), // 本地突发容量
                properties.rateLimit().localBucketIdleTtl().toMillis(), // 本地桶空闲 TTL 毫秒
                Clock.systemUTC()); // 使用 UTC 系统时钟
        this.redisAllowed = counter(meterRegistry, "redis", "allowed"); // 注册 Redis 放行指标
        this.redisRejected = counter(meterRegistry, "redis", "rejected"); // 注册 Redis 拒绝指标
        this.localAllowed = counter(meterRegistry, "local", "allowed"); // 注册本地放行指标
        this.localRejected = counter(meterRegistry, "local", "rejected"); // 注册本地拒绝指标
        this.redisErrors = Counter.builder("account_gateway_rate_limit_redis_errors_total") // 构建 Redis 错误计数器
                .description("Redis rate limiter failures that caused local conservative fallback") // 指标描述
                .register(meterRegistry); // 注册到指标注册表
    }

    public Mono<Decision> acquire(String key) { // 对给定键申请一次限流令牌
        GatewayProperties.RateLimit config = properties.rateLimit(); // 读取限流配置
        if (!config.enabled()) { // 限流未启用
            return Mono.just(new Decision(true, Source.DISABLED)); // 直接放行
        }
        long now = System.currentTimeMillis(); // 当前毫秒时间戳，供 Lua 脚本计算补充令牌
        List<String> args = List.of( // Lua 脚本参数列表
                Long.toString(config.redisRatePerSecond()), // 每秒补充速率
                Long.toString(config.redisBurstCapacity()), // 突发容量
                Long.toString(now), // 当前时间戳
                "1"); // 本次申请令牌数
        return redis.execute(script, List.of(config.keyPrefix() + key), args) // 在 Redis 执行令牌桶脚本
                .single() // 取唯一结果
                .map(result -> { // 映射脚本返回值
                    boolean allowed = result == 1L; // 1 表示放行，其他表示拒绝
                    (allowed ? redisAllowed : redisRejected).increment(); // 记录 Redis 限流指标
                    return new Decision(allowed, Source.REDIS); // 返回 Redis 来源的决策
                })
                .timeout(config.redisTimeout()) // Redis 执行超时
                .onErrorResume(error -> { // Redis 失败时降级到本地限流
                    redisErrors.increment(); // 记录 Redis 错误
                    boolean allowed = localBuckets.tryAcquire(key); // 本地令牌桶尝试获取
                    (allowed ? localAllowed : localRejected).increment(); // 记录本地限流指标
                    return Mono.just(new Decision(allowed, Source.LOCAL_FALLBACK)); // 返回本地降级决策
                });
    }

    private Counter counter(MeterRegistry registry, String source, String decision) { // 创建带标签的限流计数器
        return Counter.builder("account_gateway_rate_limit_requests_total") // 限流请求总数指标名
                .tag("source", source) // 限流来源标签（redis/local）
                .tag("decision", decision) // 决策标签（allowed/rejected）
                .register(registry); // 注册到指标注册表
    }

    public record Decision(boolean allowed, Source source) { // 限流决策：是否放行及决策来源
    }

    public enum Source { // 限流决策来源枚举
        REDIS, // Redis 分布式令牌桶
        LOCAL_FALLBACK, // Redis 失败后的本地保守降级
        DISABLED // 限流功能已关闭
    }

    static final class LocalTokenBuckets { // 进程内本地令牌桶集合
        private final Map<String, Bucket> buckets = new ConcurrentHashMap<>(); // 按限流键存储令牌桶
        private final double tokensPerMillis; // 每毫秒补充的令牌数
        private final long capacity; // 桶最大容量
        private final long idleTtlMillis; // 空闲桶过期毫秒数
        private final Clock clock; // 时钟，用于获取当前时间
        private final AtomicLong operationCount = new AtomicLong(); // 操作计数，用于周期性清理

        LocalTokenBuckets(long ratePerSecond, long capacity, long idleTtlMillis, Clock clock) { // 初始化本地桶参数
            this.tokensPerMillis = ratePerSecond / 1000.0d; // 将每秒速率转换为每毫秒速率
            this.capacity = capacity; // 保存桶容量
            this.idleTtlMillis = idleTtlMillis; // 保存空闲 TTL
            this.clock = clock; // 保存时钟引用
        }

        boolean tryAcquire(String key) { // 尝试从本地桶获取一个令牌
            long now = clock.millis(); // 当前毫秒时间戳
            Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity, now)); // 不存在则创建新桶
            boolean allowed = bucket.tryAcquire(now, capacity, tokensPerMillis); // 桶内尝试扣减令牌
            if ((operationCount.incrementAndGet() & 1023) == 0) { // 每 1024 次操作触发一次清理
                buckets.entrySet().removeIf(entry -> now - entry.getValue().lastSeenMillis() > idleTtlMillis); // 移除空闲过期桶
            }
            return allowed; // 返回是否获取成功
        }
    }

    static final class Bucket { // 单个本地令牌桶
        private double tokens; // 当前剩余令牌数
        private long lastRefillMillis; // 上次补充令牌的时间戳
        private long lastSeenMillis; // 上次访问时间戳，用于空闲清理

        Bucket(long capacity, long now) { // 初始化桶为满容量状态
            this.tokens = capacity; // 初始令牌等于容量
            this.lastRefillMillis = now; // 记录补充时间
            this.lastSeenMillis = now; // 记录访问时间
        }

        synchronized boolean tryAcquire(long now, long capacity, double tokensPerMillis) { // 线程安全地尝试获取令牌
            long elapsed = Math.max(0, now - lastRefillMillis); // 距上次补充经过的毫秒数
            tokens = Math.min(capacity, tokens + elapsed * tokensPerMillis); // 按速率补充并封顶
            lastRefillMillis = now; // 更新补充时间
            lastSeenMillis = now; // 更新访问时间
            if (tokens < 1.0d) { // 令牌不足
                return false; // 拒绝请求
            }
            tokens -= 1.0d; // 扣减一个令牌
            return true; // 放行请求
        }

        synchronized long lastSeenMillis() { // 返回上次访问时间戳
            return lastSeenMillis; // 供空闲清理判断使用
        }
    }
}
