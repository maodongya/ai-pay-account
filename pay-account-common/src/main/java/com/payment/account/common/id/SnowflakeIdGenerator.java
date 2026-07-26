package com.payment.account.common.id; // 雪花 ID 生成器所在包

import java.time.Clock; // 可注入时钟（便于测试）

/**
 * Thread-safe 64-bit ID generator: timestamp(41) + worker(10) + sequence(12). // 线程安全 64 位 ID：41 位时间戳 + 10 位机器 + 12 位序列
 */
public final class SnowflakeIdGenerator implements IdGenerator { // 雪花算法 ID 生成器实现
    private static final long EPOCH = 1_704_067_200_000L; // 2024-01-01 UTC // 纪元起点毫秒时间戳
    private static final long WORKER_BITS = 10L; // 机器 ID 占用位数
    private static final long SEQUENCE_BITS = 12L; // 毫秒内序列占用位数
    private static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1; // 机器 ID 最大值
    private static final long SEQUENCE_MASK = (1L << SEQUENCE_BITS) - 1; // 序列号掩码

    private final long workerId; // 当前实例机器 ID
    private final Clock clock; // 毫秒时钟
    private long lastTimestamp = -1L; // 上次生成 ID 的时间戳
    private long sequence; // 当前毫秒内的序列号

    public SnowflakeIdGenerator(long workerId) { // 公开构造：使用系统 UTC 时钟
        this(workerId, Clock.systemUTC()); // 委托可测试构造
    }

    SnowflakeIdGenerator(long workerId, Clock clock) { // 包内构造：可注入 Clock
        if (workerId < 0 || workerId > MAX_WORKER_ID) { // 机器 ID 越界
            throw new IllegalArgumentException("workerId must be between 0 and " + MAX_WORKER_ID); // 抛非法参数异常
        }
        this.workerId = workerId; // 赋值机器 ID
        this.clock = clock; // 赋值时钟
    }

    @Override // 实现 IdGenerator
    public synchronized long nextId() { // 线程安全生成下一个 ID
        long timestamp = clock.millis(); // 当前毫秒时间戳
        if (timestamp < lastTimestamp) { // 时钟回拨
            throw new IllegalStateException("Clock moved backwards"); // 抛非法状态异常
        }
        if (timestamp == lastTimestamp) { // 同一毫秒内
            sequence = (sequence + 1) & SEQUENCE_MASK; // 序列递增并掩码
            if (sequence == 0) { // 序列溢出
                timestamp = waitNextMillis(lastTimestamp); // 自旋等待下一毫秒
            }
        } else { // 新的毫秒
            sequence = 0; // 序列重置为 0
        }
        lastTimestamp = timestamp; // 更新上次时间戳
        return ((timestamp - EPOCH) << (WORKER_BITS + SEQUENCE_BITS)) // 时间戳左移占高位
                | (workerId << SEQUENCE_BITS) // 机器 ID 占中位
                | sequence; // 序列占低位
    }

    private long waitNextMillis(long timestamp) { // 自旋直到进入下一毫秒
        long now; // 当前毫秒
        do { // 循环等待
            Thread.onSpinWait(); // CPU 友好自旋提示
            now = clock.millis(); // 重新读时钟
        } while (now <= timestamp); // 直到时间戳前进
        return now; // 返回新毫秒时间戳
    }
}
