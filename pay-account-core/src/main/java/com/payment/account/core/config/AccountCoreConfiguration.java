package com.payment.account.core.config;

import com.payment.account.common.id.AccountNoGenerator;
import com.payment.account.common.id.IdGenerator;
import com.payment.account.common.id.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
@ComponentScan(basePackages = "com.payment.account.core")
public class AccountCoreConfiguration {

    @Bean
    IdGenerator idGenerator(@Value("${account.id.worker-id:1}") long workerId) {
        return new SnowflakeIdGenerator(workerId);
    }

    @Bean
    AccountNoGenerator accountNoGenerator(IdGenerator idGenerator) {
        return new AccountNoGenerator(idGenerator);
    }
}
