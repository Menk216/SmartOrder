package com.restaurant.gateway.controller;

import com.restaurant.gateway.filter.GatewayRequestLoggingFilter;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.netty.handler.timeout.ReadTimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;

/**
 * Controller xử lý Fallback khi Circuit Breaker tại API Gateway kích hoạt
 * (dịch vụ đích không khả dụng, ngắt mạch hoặc phản hồi quá thời gian).
 */
@RestController
@Slf4j
public class GatewayFallbackController {

    private static final MediaType UTF8_JSON = new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8);

    @RequestMapping("/fallback/service-unavailable")
    public Mono<ResponseEntity<Map<String, Object>>> serviceUnavailableFallback(ServerWebExchange exchange) {
        Set<URI> originalUrls = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        Throwable executionException = exchange.getAttribute(ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);
        String savedOriginalPath = exchange.getAttribute(GatewayRequestLoggingFilter.ORIGINAL_PATH_ATTR);

        if (route == null && (originalUrls == null || originalUrls.isEmpty()) && executionException == null) {
            return Mono.just(buildErrorResponse(
                    exchange.getRequest().getURI().getRawPath(),
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy đường dẫn API phù hợp trên API Gateway."
            ));
        }

        String originalPath = resolveOriginalPath(exchange, savedOriginalPath, originalUrls);
        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        String message = "Dịch vụ đích hiện không khả dụng. Vui lòng thử lại sau ít phút.";

        if (hasCause(executionException, CallNotPermittedException.class)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            message = "Dịch vụ đích tạm thời bị ngắt mạch (Circuit Breaker OPEN) do gặp sự cố liên tiếp. Vui lòng thử lại sau ít giây.";
        } else if (hasCause(executionException, TimeoutException.class)
                || hasCause(executionException, ReadTimeoutException.class)) {
            status = HttpStatus.GATEWAY_TIMEOUT;
            message = "Dịch vụ đích phản hồi quá thời gian quy định.";
        }

        log.warn("Kích hoạt Circuit Breaker fallback [{}] cho đường dẫn {}: {}",
                status.value(),
                originalPath,
                executionException != null ? executionException.getMessage() : "Downstream status failure");

        return Mono.just(buildErrorResponse(originalPath, status, message));
    }

    private String resolveOriginalPath(ServerWebExchange exchange, String savedOriginalPath, Set<URI> originalUrls) {
        if (StringUtils.hasText(savedOriginalPath)) {
            return savedOriginalPath;
        }
        if (originalUrls != null && !originalUrls.isEmpty()) {
            return originalUrls.iterator().next().getRawPath();
        }
        return exchange.getRequest().getURI().getRawPath();
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(String path, HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", path);
        return ResponseEntity.status(status).contentType(UTF8_JSON).body(body);
    }

    private boolean hasCause(Throwable throwable, Class<? extends Throwable> targetType) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 12) {
            if (targetType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }
}
