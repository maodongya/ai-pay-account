package com.payment.account.config; // 应用配置类所在包

import org.mybatis.spring.annotation.MapperScan; // MyBatis Mapper 扫描注解
import org.springframework.context.annotation.Configuration; // Spring 配置注解

@Configuration // 声明为 Spring 配置类
@MapperScan("com.payment.account.domain.mapper") // 扫描领域层 Mapper 接口
public class MybatisPlusConfiguration { // MyBatis-Plus 全局配置类
}
