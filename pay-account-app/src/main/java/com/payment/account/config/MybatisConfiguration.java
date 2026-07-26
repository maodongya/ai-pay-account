package com.payment.account.config; // 配置类包

import com.baomidou.mybatisplus.annotation.DbType; // 数据库类型枚举
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor; // MyBatis-Plus 拦截器链
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor; // 分页内部拦截器
import org.springframework.context.annotation.Bean; // 声明 Spring Bean
import org.springframework.context.annotation.Configuration; // 标记配置类

@Configuration // MyBatis-Plus 插件配置
public class MybatisConfiguration { // 分页等 ORM 增强

    @Bean // 注册 MyBatis-Plus 拦截器
    public MybatisPlusInterceptor mybatisPlusInterceptor() { // 组装插件链
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor(); // 创建拦截器容器
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL); // MySQL 分页插件
        pagination.setMaxLimit(500L); // 单页最大 500 条
        pagination.setOverflow(false); // 页码溢出时不自动回第一页
        interceptor.addInnerInterceptor(pagination); // 加入分页拦截器
        return interceptor; // 返回供 MyBatis 使用
    }
}
