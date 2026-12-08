package com.restaurant.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Bộ lọc gắn mã tương quan X-Correlation-Id và ghi nhật ký định tuyến, thời gian phản hồi.
 */
@Component
@Slf4j
public class GatewayRequestLoggingFilter implements GlobalFilter, Ordered {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    public static final String ORIGINAL_PATH_ATTR = "gateway.originalRequestPath";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startNanos = System.nanoTime();
        String existingCorrelationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        String correlationId = StringUtils.hasText(existingCorrelationId)
                ? existingCorrelationId.trim()
                : UUID.randomUUID().toString();

        ServerHttpRequest mutatedRequest = exchange.getRequest()
                .mutate()
                .header(CORRELATION_ID_HEADER, correlationId)
                .build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        mutatedExchange.getAttributes().put(ORIGINAL_PATH_ATTR, exchange.getRequest().getURI().getRawPath());

        // Gắn header vào phản hồi trước khi commit để tránh lỗi chỉ đọc trên WebFlux response
        mutatedExchange.getResponse().beforeCommit(() -> {
            mutatedExchange.getResponse().getHeaders().set(CORRELATION_ID_HEADER, correlationId);
            return Mono.empty();
        });

        return chain.filter(mutatedExchange).doFinally(signalType -> {
            long latencyMs = (System.nanoTime() - startNanos) / 1_000_000L;
            Route route = mutatedExchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            String routeId = route != null ? route.getId() : "unmatched";
            HttpMethod method = mutatedExchange.getRequest().getMethod();
            String path = mutatedExchange.getRequest().getURI().getRawPath();
            HttpStatusCode status = mutatedExchange.getResponse().getStatusCode();
            int statusCode = status != null ? status.value() : 0;

            log.info("[Gateway] {} {} -> route={} status={} latency={}ms correlationId={}",
                    method, path, routeId, statusCode, latencyMs, correlationId);
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
