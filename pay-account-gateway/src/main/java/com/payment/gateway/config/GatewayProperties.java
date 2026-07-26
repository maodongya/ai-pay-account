package com.payment.gateway.config; // 声明当前类所属的包名

import jakarta.validation.Valid; // 导入嵌套对象校验注解
import jakarta.validation.constraints.Min; // 导入最小值校验注解
import jakarta.validation.constraints.NotBlank; // 导入非空字符串校验注解
import org.springframework.boot.context.properties.ConfigurationProperties; // 导入配置属性绑定注解
import org.springframework.validation.annotation.Validated; // 导入 Bean 校验启用注解

import java.time.Duration; // 导入时间间隔类型

@Validated // 启用配置属性 Bean 校验
@ConfigurationProperties("account.gateway") // 绑定 application 中 account.gateway 前缀配置
public record GatewayProperties( // 网关顶层配置记录，聚合各子配置块
        @NotBlank String environment, // 运行环境标识，不能为空
        @NotBlank String apiVersion, // 对外 API 版本号，不能为空
        @Valid Context context, // 请求上下文相关配置
        @Valid RateLimit rateLimit, // 限流相关配置
        @Valid Dubbo dubbo) { // Dubbo 调用相关配置

    public record Context( // 请求上下文默认值与超时配置
            @NotBlank String defaultTenant, // 默认租户 ID，请求未携带时使用
            @NotBlank String anonymousCaller, // 匿名调用方 ID，请求未携带时使用
            @Min(1) long requestTimeoutMillis) { // 单次请求总超时毫秒数，至少为 1
    }

    public record RateLimit( // 限流器配置参数
            boolean enabled, // 是否启用限流
            @NotBlank String keyPrefix, // Redis 限流键前缀
            @Min(1) long redisRatePerSecond, // Redis 令牌桶每秒补充速率
            @Min(1) long redisBurstCapacity, // Redis 令牌桶突发容量
            @Min(1) long localRatePerSecond, // 本地降级限流每秒补充速率
            @Min(1) long localBurstCapacity, // 本地降级限流突发容量
            Duration redisTimeout, // Redis 限流脚本执行超时时间
            Duration localBucketIdleTtl) { // 本地令牌桶空闲过期时间
    }

    public record Dubbo( // Dubbo 服务引用分组与超时配置
            @NotBlank String writeGroup, // 写操作服务分组名
            @NotBlank String queryGroup, // 查询服务分组名
            @NotBlank String version, // Dubbo 服务版本号
            @Min(1) int writeTimeoutMillis, // 写操作调用超时毫秒数
            @Min(1) int queryTimeoutMillis) { // 查询操作调用超时毫秒数
    }
}
