package com.payment.account.core.config; // 核心模块 Spring 配置所在包

import com.payment.account.common.id.AccountNoGenerator; // 账户号生成器
import com.payment.account.common.id.IdGenerator; // 通用 ID 生成器接口
import com.payment.account.common.id.SnowflakeIdGenerator; // 雪花算法 ID 生成器
import org.springframework.beans.factory.annotation.Value; // 注入配置属性
import org.springframework.context.annotation.Bean; // 声明 Bean 方法
import org.springframework.context.annotation.ComponentScan; // 组件扫描
import org.springframework.context.annotation.Configuration; // 配置类标记
import org.springframework.transaction.annotation.EnableTransactionManagement; // 启用声明式事务

@Configuration // 标记为 Spring 配置类
@EnableTransactionManagement // 开启 @Transactional 支持
@ComponentScan(basePackages = "com.payment.account.core") // 扫描 core 包下组件
public class AccountCoreConfiguration { // 账务核心模块 Bean 配置

    @Bean // 注册 IdGenerator Bean
    IdGenerator idGenerator(@Value("${account.id.worker-id:1}") long workerId) { // 从配置读取 workerId，默认 1
        return new SnowflakeIdGenerator(workerId); // 创建雪花 ID 生成器
    }

    @Bean // 注册 AccountNoGenerator Bean
    AccountNoGenerator accountNoGenerator(IdGenerator idGenerator) { // 依赖 IdGenerator
        return new AccountNoGenerator(idGenerator); // 创建账户号生成器
    }
}
