package com.payment.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.gateway.config.GatewayProperties;
import com.payment.gateway.ratelimit.CompositeRateLimiter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class RateLimitGlobalFilter implements WebFilter, Ordered {

    private final CompositeRateLimiter rateLimiter;
    private final GatewayProperties properties;
    private final ObjectMapper objectMapper;

    public RateLimitGlobalFilter(
            CompositeRateLimiter rateLimiter,
            GatewayProperties properties,
            ObjectMapper objectMapper) {
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!exchange.getRequest().getPath().value().startsWith("/api/")) {
            return chain.filter(exchange);
        }
        return Mono.deferContextual(contextView -> {
            RequestContextGlobalFilter.RequestContext context =
                    contextView.get(RequestContextGlobalFilter.REACTOR_CONTEXT_KEY);
            String key = String.join(":",
                    properties.environment(),
                    context.tenantId(),
                    context.callerId(),
                    exchange.getRequest().getMethod().name(),
                    normalizePath(exchange.getRequest().getPath().value()),
                    context.apiVersion());
            return rateLimiter.acquire(key).flatMap(decision -> {
                if (decision.allowed()) {
                    return chain.filter(exchange);
                }
                return reject(exchange, context, decision);
            });
        });
    }

    private Mono<Void> reject(
            ServerWebExchange exchange,
            RequestContextGlobalFilter.RequestContext context,
            CompositeRateLimiter.Decision decision) {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().set("Retry-After", "1");
        exchange.getResponse().getHeaders().set("X-RateLimit-Source", decision.source().name());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", "RATE_LIMITED");
        body.put("message", "Request was not accepted by the accounting provider");
        body.put("retryable", true);
        body.put("retryAfterMillis", 1000);
        body.put("requestId", context.requestId());
        body.put("idempotencyKey", exchange.getRequest().getHeaders().getFirst("Idempotency-Key"));
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (JsonProcessingException error) {
            byte[] bytes = "{\"code\":\"RATE_LIMITED\"}".getBytes(StandardCharsets.UTF_8);
            return exchange.getResponse().writeWith(
                    Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
        }
    }

    private String normalizePath(String path) {
        return path.replaceAll("/+$", "").replace(':', '_');
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
