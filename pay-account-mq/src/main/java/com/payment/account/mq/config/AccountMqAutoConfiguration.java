package com.payment.account.mq.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "pay.account.mq", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(AccountMqProperties.class)
@ComponentScan(basePackages = "com.payment.account.mq")
public class AccountMqAutoConfiguration {
}
