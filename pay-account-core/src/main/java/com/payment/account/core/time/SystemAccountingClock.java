package com.payment.account.core.time; // 系统会计时钟实现所在包

import org.springframework.stereotype.Component; // Spring 组件注解

import java.time.Clock; // JDK 时钟抽象
import java.time.Instant; // 时间点类型
import java.time.LocalDate; // 本地日期类型
import java.time.ZoneOffset; // 固定时区偏移

@Component // 注册为 Spring Bean
public class SystemAccountingClock implements AccountingClock { // 基于系统 UTC 时钟的会计时钟实现

    private final Clock clock; // 底层时钟实例

    public SystemAccountingClock() { // 无参构造，默认使用系统 UTC 时钟
        this(Clock.systemUTC()); // 委托给带 Clock 参数的构造器
    }

    SystemAccountingClock(Clock clock) { // 包可见构造器，便于测试注入自定义 Clock
        this.clock = clock; // 保存时钟引用
    }

    @Override // 实现接口方法
    public Instant now() { // 返回当前时刻
        return clock.instant(); // 从底层 Clock 读取 instant
    }

    @Override // 实现接口方法
    public LocalDate accountingDate() { // 返回当前会计日
        return LocalDate.now(clock.withZone(ZoneOffset.UTC)); // 按 UTC 时区取本地日期
    }
}
