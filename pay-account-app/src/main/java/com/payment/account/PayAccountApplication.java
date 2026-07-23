package com.payment.account;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableDubbo
@EnableScheduling
@MapperScan("com.payment.account.domain.mapper")
@SpringBootApplication(scanBasePackages = "com.payment.account")
public class PayAccountApplication {

    public static void main(String[] args) {
        SpringApplication.run(PayAccountApplication.class, args);
    }
}
