package com.restaurant.gateway.filter;

import com.restaurant.gateway.exception.GatewayJsonErrorWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.UriUtils;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Bộ lọc WebFlux chặn mọi truy cập từ bên ngoài vào các đường dẫn nội bộ (/api/v1/internal/**)
 * trước khi yêu cầu đi vào tầng định tuyến của API Gateway.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InternalPathBlockFilter implements WebFilter, Ordered {

    private static final String INTERNAL_PREFIX = "/api/v1/internal";

    private final GatewayJsonErrorWriter errorWriter;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().pathWithinApplication().value();
        String rawPath = exchange.getRequest().getURI().getRawPath();

        if (isInternalPath(path) || isDecodedInternalPath(rawPath)) {
            String correlationId = exchange.getRequest().getHeaders().getFirst(GatewayRequestLoggingFilter.CORRELATION_ID_HEADER);
            if (!StringUtils.hasText(correlationId)) {
                correlationId = UUID.randomUUID().toString();
            }
            exchange.getResponse().getHeaders().set(GatewayRequestLoggingFilter.CORRELATION_ID_HEADER, correlationId.trim());

            log.warn("Từ chối truy cập công khai vào đường dẫn nội bộ: {} {} correlationId={}",
                    exchange.getRequest().getMethod(), path, correlationId);
            return errorWriter.writeError(
                    exchange,
                    HttpStatus.FORBIDDEN,
                    "Không được phép truy cập đường dẫn nội bộ qua API Gateway."
            );
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private boolean isDecodedInternalPath(String rawPath) {
        if (!StringUtils.hasText(rawPath)) {
            return false;
        }
        try {
            String decoded = UriUtils.decode(rawPath, StandardCharsets.UTF_8);
            return isInternalPath(decoded);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean isInternalPath(String candidate) {
        if (!StringUtils.hasText(candidate)) {
            return false;
        }
        String collapsed = candidate.replaceAll("/+", "/");
        return collapsed.equals(INTERNAL_PREFIX) || collapsed.startsWith(INTERNAL_PREFIX + "/");
    }
}
