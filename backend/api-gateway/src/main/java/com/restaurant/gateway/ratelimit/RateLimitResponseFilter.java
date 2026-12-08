package com.restaurant.gateway.ratelimit;

import com.restaurant.gateway.exception.GatewayJsonErrorWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Bộ lọc chuẩn hóa phản hồi JSON khi RequestRateLimiter từ chối yêu cầu với mã 429 Too Many Requests.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitResponseFilter implements GlobalFilter, Ordered {

    private final GatewayJsonErrorWriter errorWriter;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(exchange.getResponse()) {
            @Override
            public Mono<Void> setComplete() {
                boolean alreadyRouted = exchange.getAttributes().containsKey(ServerWebExchangeUtils.GATEWAY_ALREADY_ROUTED_ATTR);
                if (!alreadyRouted && HttpStatus.TOO_MANY_REQUESTS.equals(getStatusCode())) {
                    String path = exchange.getRequest().getPath().pathWithinApplication().value();
                    log.warn("Vượt ngưỡng giới hạn tần suất (429 Too Many Requests) trên đường dẫn: {} {}",
                            exchange.getRequest().getMethod(), path);
                    return errorWriter.writeError(
                            getDelegate(),
                            path,
                            HttpStatus.TOO_MANY_REQUESTS,
                            "Quá nhiều yêu cầu trong thời gian ngắn. Vui lòng thử lại sau ít giây."
                    );
                }
                return super.setComplete();
            }
        };

        return chain.filter(exchange.mutate().response(decoratedResponse).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 15;
    }
}
