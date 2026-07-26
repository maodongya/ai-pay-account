package com.payment.account.access.filter; // 过滤器包声明

import jakarta.servlet.FilterChain; // Servlet 过滤器链
import jakarta.servlet.ServletException; // Servlet 异常
import jakarta.servlet.http.HttpServletRequest; // HTTP 请求
import jakarta.servlet.http.HttpServletResponse; // HTTP 响应
import org.slf4j.MDC; // 日志诊断上下文
import org.springframework.core.Ordered; // 排序优先级常量
import org.springframework.core.annotation.Order; // 指定 Bean 顺序
import org.springframework.stereotype.Component; // 注册为 Spring 组件
import org.springframework.util.StringUtils; // 字符串工具
import org.springframework.web.filter.OncePerRequestFilter; // 每请求仅执行一次的过滤器基类

import java.io.IOException; // IO 异常
import java.util.UUID; // UUID 生成器

@Component // 注册为 Spring Bean
@Order(Ordered.HIGHEST_PRECEDENCE) // 最高优先级，尽早注入链路信息
public class TraceContextFilter extends OncePerRequestFilter { // 链路追踪上下文过滤器

    public static final String TRACE_ID_HEADER = "X-Trace-Id"; // 全链路追踪 ID 请求头
    public static final String REQUEST_ID_HEADER = "X-Request-Id"; // 单次请求 ID 请求头

    @Override // 重写父类过滤方法
    protected void doFilterInternal( // 核心过滤逻辑
            HttpServletRequest request, // 入站 HTTP 请求
            HttpServletResponse response, // 出站 HTTP 响应
            FilterChain filterChain // 后续过滤器链
    ) throws ServletException, IOException { // 可能抛出 Servlet/IO 异常
        String traceId = valueOrGenerate(request.getHeader(TRACE_ID_HEADER)); // 解析或生成 traceId
        String requestId = valueOrGenerate(request.getHeader(REQUEST_ID_HEADER)); // 解析或生成 requestId
        try { // 确保 finally 中清理 MDC
            MDC.put("traceId", traceId); // 写入日志上下文 traceId
            MDC.put("requestId", requestId); // 写入日志上下文 requestId
            response.setHeader(TRACE_ID_HEADER, traceId); // 响应头回传 traceId
            response.setHeader(REQUEST_ID_HEADER, requestId); // 响应头回传 requestId
            filterChain.doFilter(request, response); // 继续执行后续过滤器与控制器
        } finally { // 无论成功失败都清理
            MDC.remove("traceId"); // 移除 traceId，避免线程池复用污染
            MDC.remove("requestId"); // 移除 requestId
        }
    }

    private String valueOrGenerate(String value) { // 有值则用，无值则生成
        return StringUtils.hasText(value) ? value : UUID.randomUUID().toString().replace("-", ""); // 去横线 UUID
    }
}
