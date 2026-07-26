package com.payment.gateway.ratelimit; // 限流组件测试包

import org.junit.jupiter.api.Test; // JUnit5 测试注解

import java.time.Clock; // 时钟抽象
import java.time.Instant; // 时间点
import java.time.ZoneId; // 时区

import static org.assertj.core.api.Assertions.assertThat; // AssertJ 断言静态导入

class LocalTokenBucketsTest { // 本地令牌桶单元测试

    @Test // 测试方法：突发后拒绝并在时间流逝后补充令牌
    void rejectsAfterConservativeBurstAndRefillsOverTime() { // 验证保守突发与随时间补充
        MutableClock clock = new MutableClock(); // 可手动推进的测试时钟
        CompositeRateLimiter.LocalTokenBuckets buckets = // 创建本地令牌桶
                new CompositeRateLimiter.LocalTokenBuckets(2, 2, 60_000, clock); // 容量2、速率2、窗口60s

        assertThat(buckets.tryAcquire("caller")).isTrue(); // 第1次获取应成功
        assertThat(buckets.tryAcquire("caller")).isTrue(); // 第2次获取应成功
        assertThat(buckets.tryAcquire("caller")).isFalse(); // 第3次应被拒绝（超出突发）

        clock.advanceMillis(500); // 推进 500ms，应补充部分令牌
        assertThat(buckets.tryAcquire("caller")).isTrue(); // 补充后应能再获取一次
        assertThat(buckets.tryAcquire("caller")).isFalse(); // 再次获取应失败
    }

    private static final class MutableClock extends Clock { // 可变测试时钟
        private long millis; // 当前毫秒时间戳

        void advanceMillis(long amount) { // 推进指定毫秒数
            millis += amount; // 累加时间
        }

        @Override
        public ZoneId getZone() { // 返回时区
            return ZoneId.of("UTC"); // 固定 UTC
        }

        @Override
        public Clock withZone(ZoneId zone) { // 切换时区（测试用返回自身）
            return this; // 忽略时区切换
        }

        @Override
        public Instant instant() { // 当前 instant
            return Instant.ofEpochMilli(millis); // 由毫秒构造
        }

        @Override
        public long millis() { // 当前毫秒
            return millis; // 返回内部时间戳
        }
    }
}
