package com.payment.account; // 应用主包

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo; // 启用 Dubbo 自动配置
import org.mybatis.spring.annotation.MapperScan; // MyBatis Mapper 扫描
import org.springframework.boot.SpringApplication; // Spring Boot 启动器
import org.springframework.boot.autoconfigure.SpringBootApplication; // 自动配置入口
import org.springframework.scheduling.annotation.EnableScheduling; // 启用定时任务

@EnableDubbo // 暴露并引用 Dubbo 服务
@EnableScheduling // 支持 @Scheduled 定时任务
@MapperScan("com.payment.account.domain.mapper") // 扫描领域层 Mapper 接口
@SpringBootApplication(scanBasePackages = "com.payment.account") // 扫描账务模块全部 Bean
public class PayAccountApplication { // 账务服务 Spring Boot 启动类

    public static void main(String[] args) { // JVM 入口
        SpringApplication.run(PayAccountApplication.class, args); // 启动 Spring 容器
    }
}
