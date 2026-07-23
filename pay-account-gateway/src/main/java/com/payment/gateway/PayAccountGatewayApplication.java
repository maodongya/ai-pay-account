package com.payment.gateway;

import com.payment.gateway.config.GatewayProperties;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@EnableDubbo
@SpringBootApplication
@EnableConfigurationProperties(GatewayProperties.class)
public class PayAccountGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(PayAccountGatewayApplication.class, args);
    }
}
