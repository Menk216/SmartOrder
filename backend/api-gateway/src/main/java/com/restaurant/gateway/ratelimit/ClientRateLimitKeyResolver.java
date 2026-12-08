package com.restaurant.gateway.ratelimit;

import com.restaurant.gateway.security.GatewayAuthenticatedUser;
import com.restaurant.gateway.security.GatewaySecurityConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/**
 * Bộ phân giải khóa giới hạn tần suất (KeyResolver) theo người dùng đã xác thực hoặc địa chỉ IP máy khách.
 * Ưu tiên định danh userId cho các yêu cầu có JWT hợp lệ để tránh xung đột khi nhiều thực khách dùng chung Wi-Fi nhà hàng.
 */
@Component("clientRateLimitKeyResolver")
public class ClientRateLimitKeyResolver implements KeyResolver {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String X_REAL_IP = "X-Real-IP";
    private static final int MAX_IP_LENGTH = 64;
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    );
    private static final Pattern IPV6_ALLOWED_CHARS = Pattern.compile("^[0-9a-fA-F:]+$");

    private final boolean trustForwardedHeaders;

    public ClientRateLimitKeyResolver(
            @Value("${gateway.rate-limit.trust-forwarded-headers:false}") boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }

    @Override
    public Mono<String> resolve(ServerWebExchange exchange) {
        Object authAttr = exchange.getAttribute(GatewaySecurityConstants.ATTR_AUTH_USER);
        if (authAttr instanceof GatewayAuthenticatedUser authUser) {
            return Mono.just(authUser.rateLimitIdentity());
        }
        return Mono.just("ip:" + resolveClientIp(exchange.getRequest()));
    }

    String resolveClientIp(ServerHttpRequest request) {
        if (trustForwardedHeaders) {
            // Lấy IP hợp lệ cuối cùng do reverse proxy tin cậy (Heroku/Nginx) nối vào cuối X-Forwarded-For để chống giả mạo đầu chuỗi
            String forwardedFor = request.getHeaders().getFirst(X_FORWARDED_FOR);
            String candidate = extractRightmostValidIp(forwardedFor);
            if (candidate != null) {
                return candidate;
            }

            String realIp = validateIpLiteral(request.getHeaders().getFirst(X_REAL_IP));
            if (realIp != null) {
                return realIp;
            }
        }

        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress != null) {
            if (remoteAddress.getAddress() != null) {
                return remoteAddress.getAddress().getHostAddress();
            }
            if (StringUtils.hasText(remoteAddress.getHostString())) {
                return remoteAddress.getHostString();
            }
        }
        return "unknown";
    }

    private String extractRightmostValidIp(String headerValue) {
        if (!StringUtils.hasText(headerValue)) {
            return null;
        }
        String[] parts = headerValue.split(",");
        for (int i = parts.length - 1; i >= 0; i--) {
            String validated = validateIpLiteral(parts[i]);
            if (validated != null) {
                return validated;
            }
        }
        return null;
    }

    private String validateIpLiteral(String rawIp) {
        if (!StringUtils.hasText(rawIp)) {
            return null;
        }
        String trimmed = rawIp.trim();
        if (trimmed.length() > MAX_IP_LENGTH) {
            return null;
        }
        if (IPV4_PATTERN.matcher(trimmed).matches()) {
            return trimmed;
        }
        if (trimmed.contains(":") && IPV6_ALLOWED_CHARS.matcher(trimmed).matches()) {
            try {
                // Chỉ phân tích cú pháp địa chỉ số thuần túy sau khi đã khớp ký tự IPv6 nên không phát sinh truy vấn DNS
                return InetAddress.getByName(trimmed).getHostAddress();
            } catch (UnknownHostException ignored) {
                return null;
            }
        }
        return null;
    }
}
