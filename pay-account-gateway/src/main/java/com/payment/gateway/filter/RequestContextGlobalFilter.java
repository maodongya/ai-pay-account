package com.payment.gateway.filter; // 声明当前类所属的包名

import com.payment.gateway.config.GatewayProperties; // 导入网关配置属性
import org.slf4j.MDC; // 导入 SLF4J 日志上下文映射工具
import org.springframework.core.Ordered; // 导入过滤器排序接口
import org.springframework.http.HttpHeaders; // 导入 HTTP 请求头类型
import org.springframework.stereotype.Component; // 导入 Spring 组件注解
import org.springframework.util.StringUtils; // 导入字符串工具类
import org.springframework.web.server.ServerWebExchange; // 导入 WebFlux 请求交换对象
import org.springframework.web.server.WebFilter; // 导入 WebFlux 过滤器接口
import org.springframework.web.server.WebFilterChain; // 导入 WebFlux 过滤器链接口
import reactor.core.publisher.Mono; // 导入 Reactor 响应式单值类型

import java.nio.charset.StandardCharsets; // 导入 UTF-8 字符集常量
import java.security.MessageDigest; // 导入消息摘要算法类
import java.security.NoSuchAlgorithmException; // 导入算法不可用异常
import java.time.Clock; // 导入时钟抽象，便于测试
import java.util.HexFormat; // 导入十六进制格式化工具
import java.util.UUID; // 导入 UUID 生成工具
import java.util.regex.Pattern; // 导入正则表达式模式类

@Component // 注册为 Spring 组件，参与 WebFlux 过滤链
public class RequestContextGlobalFilter implements WebFilter, Ordered { // 全局请求上下文构建与传播过滤器

    public static final String REACTOR_CONTEXT_KEY = RequestContext.class.getName(); // Reactor 上下文中存放 RequestContext 的键
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._:-]{1,128}"); // 合法请求头 ID 的正则模式
    private final GatewayProperties properties; // 网关配置属性
    private final Clock clock = Clock.systemUTC(); // UTC 系统时钟，用于记录请求到达时间

    public RequestContextGlobalFilter(GatewayProperties properties) { // 构造器注入配置
        this.properties = properties; // 保存配置引用
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) { // 每个请求进入时构建并传播上下文
        HttpHeaders incoming = exchange.getRequest().getHeaders(); // 读取原始请求头
        String traceId = safeHeader(incoming, "X-Trace-Id", UUID.randomUUID().toString().replace("-", "")); // 解析或生成链路追踪 ID
        String requestId = safeHeader(incoming, "X-Request-Id", UUID.randomUUID().toString()); // 解析或生成请求 ID
        String tenantId = safeHeader(incoming, "X-Tenant-Id", properties.context().defaultTenant()); // 解析或填充默认租户 ID
        String callerId = safeHeader(incoming, "X-Caller-Id", properties.context().anonymousCaller()); // 解析或填充匿名调用方 ID
        long receivedAt = clock.millis(); // 记录请求到达网关的毫秒时间戳
        RequestContext context = new RequestContext( // 组装完整请求上下文对象
                traceId, // 链路追踪 ID
                requestId, // 请求 ID
                tenantId, // 租户 ID
                callerId, // 调用方 ID
                properties.apiVersion(), // API 版本号
                clientIpDigest(exchange), // 客户端 IP 摘要
                receivedAt, // 到达时间戳
                receivedAt + properties.context().requestTimeoutMillis()); // 请求截止时间戳

        ServerWebExchange sanitized = exchange.mutate() // 基于原 exchange 构建净化后的副本
                .request(builder -> builder.headers(headers -> { // 修改下游可见的请求头
                    headers.set("X-Trace-Id", traceId); // 写入规范化 traceId
                    headers.set("X-Request-Id", requestId); // 写入规范化 requestId
                    headers.set("X-Tenant-Id", tenantId); // 写入规范化 tenantId
                    headers.set("X-Caller-Id", callerId); // 写入规范化 callerId
                    headers.set("X-Api-Version", properties.apiVersion()); // 写入 API 版本头
                    headers.remove("X-Caller-Roles"); // 移除不可信的角色头
                    headers.remove("X-Caller-Authorized"); // 移除不可信的授权头
                }))
                .build(); // 完成 exchange 构建
        sanitized.getResponse().getHeaders().set("X-Trace-Id", traceId); // 响应头回显 traceId
        sanitized.getResponse().getHeaders().set("X-Request-Id", requestId); // 响应头回显 requestId

        return chain.filter(sanitized) // 继续执行后续过滤器与路由
                .contextWrite(reactorContext -> reactorContext.put(REACTOR_CONTEXT_KEY, context)) // 将 RequestContext 写入 Reactor 上下文
                .doOnEach(signal -> { // 在信号处理时写入 MDC 便于日志关联
                    if (signal.isOnNext() || signal.isOnComplete() || signal.isOnError()) { // 仅在有效信号时设置 MDC
                        MDC.put("traceId", traceId); // 日志上下文写入 traceId
                        MDC.put("requestId", requestId); // 日志上下文写入 requestId
                    }
                })
                .doFinally(ignored -> { // 请求结束时清理 MDC，防止线程复用污染
                    MDC.remove("traceId"); // 移除 traceId
                    MDC.remove("requestId"); // 移除 requestId
                });
    }

    private String safeHeader(HttpHeaders headers, String name, String fallback) { // 安全读取请求头，非法则回退默认值
        String value = headers.getFirst(name); // 获取指定名称的首个请求头值
        return StringUtils.hasText(value) && SAFE_ID.matcher(value).matches() ? value : fallback; // 校验格式合法则使用，否则回退
    }

    private String clientIpDigest(ServerWebExchange exchange) { // 计算客户端 IP 的 SHA-256 摘要前缀
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For"); // 读取代理转发链 IP 头
        String source = StringUtils.hasText(forwarded) // 根据转发头或直连地址确定来源 IP
                ? forwarded.split(",", 2)[0].trim() // 取 X-Forwarded-For 第一个 IP
                : exchange.getRequest().getRemoteAddress() == null // 无远程地址时使用 unknown
                ? "unknown" // 无法获取 IP 时的占位值
                : exchange.getRequest().getRemoteAddress().getAddress().getHostAddress(); // 直连客户端 IP
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8)); // 对来源 IP 做 SHA-256 摘要
            return HexFormat.of().formatHex(digest, 0, 12); // 返回前 12 字节的十六进制字符串
        } catch (NoSuchAlgorithmException impossible) { // SHA-256 在标准 JRE 中必然存在
            throw new IllegalStateException("SHA-256 is unavailable", impossible); // 算法缺失时抛出非法状态异常
        }
    }

    @Override
    public int getOrder() { // 定义过滤器在链中的执行顺序
        return Ordered.HIGHEST_PRECEDENCE; // 最高优先级，确保最先构建请求上下文
    }

    public record RequestContext( // 贯穿网关与 Dubbo 调用的请求上下文
            String traceId, // 链路追踪 ID
            String requestId, // 请求 ID
            String tenantId, // 租户 ID
            String callerId, // 调用方 ID
            String apiVersion, // API 版本
            String clientIpDigest, // 客户端 IP 摘要
            long receivedAtMillis, // 请求到达毫秒时间戳
            long deadlineMillis) { // 请求截止毫秒时间戳

        public long remainingMillis() { // 计算距离截止时间的剩余毫秒数
            return Math.max(0, deadlineMillis - System.currentTimeMillis()); // 不小于 0 的剩余时间
        }
    }
}
