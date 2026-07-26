package com.payment.gateway.dubbo; // 声明当前类所属的包名

import com.payment.gateway.dubbo.AccountDubboClientAdapter.GatewayRpcException; // 导入网关 RPC 异常类型
import jakarta.validation.ConstraintViolationException; // 导入 Bean 校验约束违反异常
import org.springframework.http.HttpStatus; // 导入 HTTP 状态码枚举
import org.springframework.http.ResponseEntity; // 导入 HTTP 响应实体封装
import org.springframework.web.bind.support.WebExchangeBindException; // 导入 WebFlux 请求绑定异常
import org.springframework.web.bind.annotation.ExceptionHandler; // 导入异常处理方法注解
import org.springframework.web.bind.annotation.RestControllerAdvice; // 导入全局 REST 异常处理注解
import org.springframework.web.server.ServerWebExchange; // 导入 WebFlux 请求交换对象

@RestControllerAdvice // 全局捕获控制器层异常并统一返回 JSON
public class GatewayExceptionHandler { // 网关统一异常处理器

    @ExceptionHandler(GatewayRpcException.class) // 处理 Dubbo 调用映射后的 RPC 异常
    public ResponseEntity<ErrorResponse> handleRpc( // 返回带 HTTP 状态与错误体的响应
            GatewayRpcException error, // 捕获到的网关 RPC 异常
            ServerWebExchange exchange) { // 当前 WebFlux 请求上下文
        return ResponseEntity.status(error.status()).body(new ErrorResponse( // 按异常状态码构造错误响应体
                error.code(), // 业务错误码
                error.getMessage(), // 错误描述信息
                error.retryable(), // 是否可重试
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"), // 回显请求 ID
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key"))); // 回显幂等键
    }

    @ExceptionHandler({WebExchangeBindException.class, ConstraintViolationException.class}) // 处理参数绑定与校验失败
    public ResponseEntity<ErrorResponse> handleValidation( // 返回 400 参数错误响应
            Exception error, // 校验相关异常
            ServerWebExchange exchange) { // 当前 WebFlux 请求上下文
        return ResponseEntity.badRequest().body(new ErrorResponse( // 构造 400 错误响应
                "INVALID_ARGUMENT", // 固定错误码：参数无效
                "Request validation failed", // 固定错误描述
                false, // 参数错误不可重试
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"), // 回显请求 ID
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key"))); // 回显幂等键
    }

    @ExceptionHandler(Throwable.class) // 兜底处理未预期的所有异常
    public ResponseEntity<ErrorResponse> handleUnexpected( // 返回 500 内部错误响应
            Throwable error, // 未捕获的异常
            ServerWebExchange exchange) { // 当前 WebFlux 请求上下文
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse( // 构造 500 错误响应
                "GATEWAY_ERROR", // 固定错误码：网关内部错误
                "Unexpected gateway error", // 固定错误描述
                false, // 未知错误不可重试
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"), // 回显请求 ID
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key"))); // 回显幂等键
    }

    public record ErrorResponse( // 统一错误响应 JSON 结构
            String code, // 业务错误码
            String message, // 人类可读错误信息
            boolean retryable, // 客户端是否应重试
            String requestId, // 关联请求 ID
            String idempotencyKey) { // 关联幂等键
    }
}
