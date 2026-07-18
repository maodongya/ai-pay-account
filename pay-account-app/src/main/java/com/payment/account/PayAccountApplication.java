package com.payment.account; // 应用主类所在根包

import org.springframework.boot.SpringApplication; // Spring Boot 启动类
import org.springframework.boot.autoconfigure.SpringBootApplication; // 自动配置注解

@SpringBootApplication(scanBasePackages = "com.payment.account") // 扫描账户中心全部子包
public class PayAccountApplication { // 账户中心应用入口

    public static void main(String[] args) { // JVM 主入口
        SpringApplication.run(PayAccountApplication.class, args); // 启动 Spring Boot 应用
    }
}
