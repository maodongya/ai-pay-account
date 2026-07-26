package com.payment.gateway.filter; // 声明当前类所属的包名

import com.fasterxml.jackson.core.JsonProcessingException; // 导入 JSON 序列化异常
import com.fasterxml.jackson.databind.ObjectMapper; // 导入 Jackson JSON 映射器
import com.payment.gateway.config.GatewayProperties; // 导入网关配置属性
import com.payment.gateway.ratelimit.CompositeRateLimiter; // 导入复合限流器
import org.springframework.core.Ordered; // 导入过滤器排序接口
import org.springframework.core.io.buffer.DataBuffer; // 导入响应数据缓冲区类型
import org.springframework.http.HttpStatus; // 导入 HTTP 状态码枚举
import org.springframework.http.MediaType; // 导入媒体类型常量
import org.springframework.stereotype.Component; // 导入 Spring 组件注解
import org.springframework.web.server.ServerWebExchange; // 导入 WebFlux 请求交换对象
import org.springframework.web.server.WebFilter; // 导入 WebFlux 过滤器接口
import org.springframework.web.server.WebFilterChain; // 导入 WebFlux 过滤器链接口
import reactor.core.publisher.Mono; // 导入 Reactor 响应式单值类型

import java.nio.charset.StandardCharsets; // 导入 UTF-8 字符集常量
import java.util.LinkedHashMap; // 导入保持插入顺序的 Map 实现
import java.util.Map; // 导入 Map 接口

@Component // 注册为 Spring 组件，参与 WebFlux 过滤链
public class RateLimitGlobalFilter implements WebFilter, Ordered { // 对 /api/ 路径执行全局限流的全局过滤器

    private final CompositeRateLimiter rateLimiter; // 复合限流器（Redis + 本地降级）
    private final GatewayProperties properties; // 网关配置属性
    private final ObjectMapper objectMapper; // JSON 序列化器，用于构造限流响应体

    public RateLimitGlobalFilter( // 构造器注入依赖
            CompositeRateLimiter rateLimiter, // 限流器实例
            GatewayProperties properties, // 配置属性
            ObjectMapper objectMapper) { // JSON 映射器
        this.rateLimiter = rateLimiter; // 保存限流器引用
        this.properties = properties; // 保存配置引用
        this.objectMapper = objectMapper; // 保存 JSON 映射器引用
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) { // 请求进入时判断是否限流
        if (!exchange.getRequest().getPath().value().startsWith("/api/")) { // 非 API 路径跳过限流
            return chain.filter(exchange); // 直接放行
        }
        return Mono.deferContextual(contextView -> { // 延迟读取 Reactor 上下文中的 RequestContext
            RequestContextGlobalFilter.RequestContext context = // 从 Reactor 上下文获取请求上下文
                    contextView.get(RequestContextGlobalFilter.REACTOR_CONTEXT_KEY);
            String key = String.join(":", // 拼接限流键：环境:租户:调用方:方法:路径:版本
                    properties.environment(), // 运行环境
                    context.tenantId(), // 租户 ID
                    context.callerId(), // 调用方 ID
                    exchange.getRequest().getMethod().name(), // HTTP 方法名
                    normalizePath(exchange.getRequest().getPath().value()), // 规范化后的路径
                    context.apiVersion()); // API 版本
            return rateLimiter.acquire(key).flatMap(decision -> { // 向限流器申请令牌
                if (decision.allowed()) { // 限流通过
                    return chain.filter(exchange); // 继续后续过滤器链
                }
                return reject(exchange, context, decision); // 限流拒绝，返回 429 响应
            });
        });
    }

    private Mono<Void> reject( // 构造并写入限流拒绝响应
            ServerWebExchange exchange, // 当前请求交换对象
            RequestContextGlobalFilter.RequestContext context, // 请求上下文
            CompositeRateLimiter.Decision decision) { // 限流决策结果
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS); // 设置 HTTP 429 状态码
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON); // 响应体为 JSON
        exchange.getResponse().getHeaders().set("Retry-After", "1"); // 建议客户端 1 秒后重试
        exchange.getResponse().getHeaders().set("X-RateLimit-Source", decision.source().name()); // 标明限流决策来源
        Map<String, Object> body = new LinkedHashMap<>(); // 构造有序 JSON 响应体
        body.put("code", "RATE_LIMITED"); // 业务错误码：被限流
        body.put("message", "Request was not accepted by the accounting provider"); // 错误描述信息
        body.put("retryable", true); // 限流错误可重试
        body.put("retryAfterMillis", 1000); // 建议重试间隔毫秒数
        body.put("requestId", context.requestId()); // 关联请求 ID
        body.put("idempotencyKey", exchange.getRequest().getHeaders().getFirst("Idempotency-Key")); // 关联幂等键
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body); // 将响应体序列化为字节数组
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes); // 包装为 DataBuffer
            return exchange.getResponse().writeWith(Mono.just(buffer)); // 写入响应并结束
        } catch (JsonProcessingException error) { // JSON 序列化失败时的兜底
            byte[] bytes = "{\"code\":\"RATE_LIMITED\"}".getBytes(StandardCharsets.UTF_8); // 最小化 JSON 兜底体
            return exchange.getResponse().writeWith( // 写入兜底响应
                    Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
        }
    }

    private String normalizePath(String path) { // 规范化路径用于限流键，避免键冲突
        return path.replaceAll("/+$", "").replace(':', '_'); // 去除末尾斜杠并将冒号替换为下划线
    }

    @Override
    public int getOrder() { // 定义过滤器在链中的执行顺序
        return Ordered.HIGHEST_PRECEDENCE + 10; // 在 RequestContextGlobalFilter 之后执行
    }
}
