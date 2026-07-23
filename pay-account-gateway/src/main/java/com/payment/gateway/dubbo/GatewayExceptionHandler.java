package com.payment.gateway.dubbo;

import com.payment.gateway.dubbo.AccountDubboClientAdapter.GatewayRpcException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(GatewayRpcException.class)
    public ResponseEntity<ErrorResponse> handleRpc(
            GatewayRpcException error,
            ServerWebExchange exchange) {
        return ResponseEntity.status(error.status()).body(new ErrorResponse(
                error.code(),
                error.getMessage(),
                error.retryable(),
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"),
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key")));
    }

    @ExceptionHandler({WebExchangeBindException.class, ConstraintViolationException.class})
    public ResponseEntity<ErrorResponse> handleValidation(
            Exception error,
            ServerWebExchange exchange) {
        return ResponseEntity.badRequest().body(new ErrorResponse(
                "INVALID_ARGUMENT",
                "Request validation failed",
                false,
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"),
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key")));
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Throwable error,
            ServerWebExchange exchange) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse(
                "GATEWAY_ERROR",
                "Unexpected gateway error",
                false,
                exchange.getRequest().getHeaders().getFirst("X-Request-Id"),
                exchange.getRequest().getHeaders().getFirst("Idempotency-Key")));
    }

    public record ErrorResponse(
            String code,
            String message,
            boolean retryable,
            String requestId,
            String idempotencyKey) {
    }
}
