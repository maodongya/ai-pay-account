package com.payment.gateway; // 声明当前类所属的包名

import com.payment.gateway.config.GatewayProperties; // 导入网关配置属性类
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo; // 导入 Dubbo 启用注解
import org.springframework.boot.SpringApplication; // 导入 Spring Boot 应用启动类
import org.springframework.boot.autoconfigure.SpringBootApplication; // 导入 Spring Boot 自动配置注解
import org.springframework.boot.context.properties.EnableConfigurationProperties; // 导入配置属性绑定启用注解

@EnableDubbo // 启用 Dubbo 服务引用与暴露能力
@SpringBootApplication // 标记为 Spring Boot 主应用并启用自动配置
@EnableConfigurationProperties(GatewayProperties.class) // 启用 GatewayProperties 配置属性绑定
public class PayAccountGatewayApplication { // 账务网关 Spring Boot 启动入口类

    public static void main(String[] args) { // JVM 程序入口方法
        SpringApplication.run(PayAccountGatewayApplication.class, args); // 启动 Spring Boot 应用
    }
}
