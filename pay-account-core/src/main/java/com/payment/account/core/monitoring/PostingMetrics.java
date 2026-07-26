package com.payment.account.core.monitoring; // 过账监控指标所在包

import io.micrometer.core.instrument.Counter; // Micrometer 计数器
import io.micrometer.core.instrument.MeterRegistry; // 指标注册表
import io.micrometer.core.instrument.Timer; // Micrometer 计时器
import org.springframework.stereotype.Component; // Spring 组件注解

import java.time.Duration; // 时间间隔类型
import java.util.concurrent.Callable; // 可调用任务接口

@Component // 注册为 Spring Bean
public class PostingMetrics { // 过账流程 Micrometer 指标封装

    private final MeterRegistry registry; // 指标注册表

    public PostingMetrics(MeterRegistry registry) { // 构造器注入 MeterRegistry
        this.registry = registry; // 保存注册表引用
    }

    public <T> T record(String businessType, Callable<T> action) { // 记录过账执行耗时与成功/失败计数
        Timer.Sample sample = Timer.start(registry); // 启动计时采样
        try {
            T result = action.call(); // 执行过账逻辑
            counter(businessType, "success").increment(); // 成功计数 +1
            return result; // 返回执行结果
        } catch (RuntimeException runtimeException) { // 捕获运行时异常
            counter(businessType, "failure").increment(); // 失败计数 +1
            throw runtimeException; // 原样抛出
        } catch (Exception exception) { // 捕获受检异常
            counter(businessType, "failure").increment(); // 失败计数 +1
            throw new IllegalStateException("Posting execution failed", exception); // 包装为非法状态异常
        } finally {
            sample.stop(Timer.builder("account.posting.duration") // 停止计时并注册 duration 指标
                    .description("End-to-end posting execution duration") // 指标描述
                    .tag("businessType", safeTag(businessType)) // 按业务类型打标签
                    .publishPercentileHistogram() // 发布分位直方图
                    .minimumExpectedValue(Duration.ofMillis(1)) // 预期最小耗时 1ms
                    .maximumExpectedValue(Duration.ofSeconds(10)) // 预期最大耗时 10s
                    .register(registry)); // 注册到 MeterRegistry
        }
    }

    public void idempotentHit(String businessType) { // 记录幂等命中次数
        Counter.builder("account.posting.idempotent") // 幂等命中计数器
                .tag("businessType", safeTag(businessType)) // 业务类型标签
                .register(registry) // 注册计数器
                .increment(); // 计数 +1
    }

    public void concurrentConflict(String ledgerCell) { // 记录余额并发冲突次数
        Counter.builder("account.balance.concurrent.conflict") // 并发冲突计数器
                .tag("ledgerCell", safeTag(ledgerCell)) // 账簿单元标签
                .register(registry) // 注册计数器
                .increment(); // 计数 +1
    }

    private Counter counter(String businessType, String result) { // 创建过账总数计数器（按结果分维度）
        return Counter.builder("account.posting.total") // 过账请求总数
                .description("Posting requests by bounded business type and result") // 指标描述
                .tag("businessType", safeTag(businessType)) // 业务类型标签
                .tag("result", result) // 结果标签 success/failure
                .register(registry); // 注册并返回
    }

    private String safeTag(String value) { // 将标签值规范化为非空字符串
        return value == null || value.isBlank() ? "unknown" : value; // null 或空白则返回 unknown
    }
}
