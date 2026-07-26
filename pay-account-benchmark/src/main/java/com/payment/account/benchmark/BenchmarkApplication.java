package com.payment.account.benchmark; // 压测模块主包

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo; // 启用 Dubbo 客户端
import org.springframework.boot.SpringApplication; // Spring Boot 启动器
import org.springframework.boot.autoconfigure.SpringBootApplication; // 自动配置入口

@EnableDubbo // 引用远程 Dubbo 服务
@SpringBootApplication // 独立压测应用入口
public class BenchmarkApplication { // Dubbo 压测客户端启动类

    public static void main(String[] args) { // JVM 入口
        SpringApplication.run(BenchmarkApplication.class, args); // 启动压测进程
    }
}
