package com.payment.gateway.filter;

import com.payment.gateway.config.GatewayProperties;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class RequestContextGlobalFilter implements WebFilter, Ordered {

    public static final String REACTOR_CONTEXT_KEY = RequestContext.class.getName();
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private final GatewayProperties properties;
    private final Clock clock = Clock.systemUTC();

    public RequestContextGlobalFilter(GatewayProperties properties) {
        this.properties = properties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpHeaders incoming = exchange.getRequest().getHeaders();
        String traceId = safeHeader(incoming, "X-Trace-Id", UUID.randomUUID().toString().replace("-", ""));
        String requestId = safeHeader(incoming, "X-Request-Id", UUID.randomUUID().toString());
        String tenantId = safeHeader(incoming, "X-Tenant-Id", properties.context().defaultTenant());
        String callerId = safeHeader(incoming, "X-Caller-Id", properties.context().anonymousCaller());
        long receivedAt = clock.millis();
        RequestContext context = new RequestContext(
                traceId,
                requestId,
                tenantId,
                callerId,
                properties.apiVersion(),
                clientIpDigest(exchange),
                receivedAt,
                receivedAt + properties.context().requestTimeoutMillis());

        ServerWebExchange sanitized = exchange.mutate()
                .request(builder -> builder.headers(headers -> {
                    headers.set("X-Trace-Id", traceId);
                    headers.set("X-Request-Id", requestId);
                    headers.set("X-Tenant-Id", tenantId);
                    headers.set("X-Caller-Id", callerId);
                    headers.set("X-Api-Version", properties.apiVersion());
                    headers.remove("X-Caller-Roles");
                    headers.remove("X-Caller-Authorized");
                }))
                .build();
        sanitized.getResponse().getHeaders().set("X-Trace-Id", traceId);
        sanitized.getResponse().getHeaders().set("X-Request-Id", requestId);

        return chain.filter(sanitized)
                .contextWrite(reactorContext -> reactorContext.put(REACTOR_CONTEXT_KEY, context))
                .doOnEach(signal -> {
                    if (signal.isOnNext() || signal.isOnComplete() || signal.isOnError()) {
                        MDC.put("traceId", traceId);
                        MDC.put("requestId", requestId);
                    }
                })
                .doFinally(ignored -> {
                    MDC.remove("traceId");
                    MDC.remove("requestId");
                });
    }

    private String safeHeader(HttpHeaders headers, String name, String fallback) {
        String value = headers.getFirst(name);
        return StringUtils.hasText(value) && SAFE_ID.matcher(value).matches() ? value : fallback;
    }

    private String clientIpDigest(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        String source = StringUtils.hasText(forwarded)
                ? forwarded.split(",", 2)[0].trim()
                : exchange.getRequest().getRemoteAddress() == null
                ? "unknown"
                : exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    public record RequestContext(
            String traceId,
            String requestId,
            String tenantId,
            String callerId,
            String apiVersion,
            String clientIpDigest,
            long receivedAtMillis,
            long deadlineMillis) {

        public long remainingMillis() {
            return Math.max(0, deadlineMillis - System.currentTimeMillis());
        }
    }
}
