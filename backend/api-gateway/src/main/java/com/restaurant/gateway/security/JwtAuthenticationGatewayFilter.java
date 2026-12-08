package com.restaurant.gateway.security;

import com.restaurant.gateway.exception.GatewayJsonErrorWriter;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriUtils;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Bộ lọc xác thực JWT và kiểm tra quyền truy cập sơ bộ ngay tại biên API Gateway.
 * Chặn sớm các yêu cầu thiếu token, token sai chữ ký/hết hạn hoặc không đủ vai trò trước khi định tuyến xuống microservice.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationGatewayFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";

    private final GatewayJwtService jwtService;
    private final GatewayJsonErrorWriter errorWriter;

    @Value("${gateway.security.enabled:true}")
    private boolean securityEnabled;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest originalRequest = exchange.getRequest();
        HttpMethod method = originalRequest.getMethod();
        String path = originalRequest.getPath().pathWithinApplication().value();
        String rawPath = originalRequest.getURI().getRawPath();

        // Chặn các chuỗi đường dẫn bất thường (kể cả biến thể percent-encoding) nhằm tránh vượt qua kiểm tra công khai
        if (hasSuspiciousPath(path) || hasSuspiciousRawPath(rawPath)) {
            log.warn("Từ chối đường dẫn chứa ký tự điều hướng hoặc mã hóa không hợp lệ: {}", rawPath);
            return errorWriter.writeError(exchange, HttpStatus.FORBIDDEN, "Đường dẫn yêu cầu không hợp lệ.");
        }

        // Luôn gỡ bỏ header danh tính do client tự gửi để chống giả mạo
        ServerHttpRequest.Builder requestBuilder = originalRequest.mutate()
                .headers(headers -> {
                    headers.remove(GatewaySecurityConstants.HEADER_USER_ID);
                    headers.remove(GatewaySecurityConstants.HEADER_USERNAME);
                    headers.remove(GatewaySecurityConstants.HEADER_USER_ROLE);
                });

        if (HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        boolean publicEndpoint = isPublicEndpoint(method, path);
        String authHeader = originalRequest.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        GatewayAuthenticatedUser authenticatedUser = null;

        if (StringUtils.hasText(authHeader)) {
            if (!startsWithBearerIgnoreCase(authHeader)) {
                if (securityEnabled && !publicEndpoint) {
                    log.warn("Từ chối yêu cầu vì Authorization header không đúng định dạng Bearer: {} {}", method, path);
                    return errorWriter.writeError(
                            exchange,
                            HttpStatus.UNAUTHORIZED,
                            "Định dạng Authorization header không hợp lệ. Yêu cầu Bearer token."
                    );
                }
            } else {
                String token = authHeader.substring(BEARER_PREFIX.length()).trim();
                try {
                    authenticatedUser = jwtService.parseAndValidate(token);
                    // Chuẩn hóa tiền tố Bearer đúng chữ hoa/thường để tương thích đồng nhất với các service phía sau
                    requestBuilder.header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + token);
                } catch (JwtException | IllegalArgumentException ex) {
                    if (securityEnabled && !publicEndpoint) {
                        log.warn("Từ chối JWT không hợp lệ tại biên cho {} {}: {}", method, path, ex.getMessage());
                        return errorWriter.writeError(
                                exchange,
                                HttpStatus.UNAUTHORIZED,
                                "Token xác thực không hợp lệ hoặc đã hết hạn. Vui lòng đăng nhập lại."
                        );
                    }
                    log.debug("Bỏ qua token không hợp lệ trên endpoint công khai {} {}: {}", method, path, ex.getMessage());
                }
            }
        }

        if (authenticatedUser != null) {
            exchange.getAttributes().put(GatewaySecurityConstants.ATTR_AUTH_USER, authenticatedUser);
            requestBuilder.header(GatewaySecurityConstants.HEADER_USERNAME, authenticatedUser.username());
            requestBuilder.header(GatewaySecurityConstants.HEADER_USER_ROLE, authenticatedUser.role());
            if (authenticatedUser.userId() != null) {
                requestBuilder.header(GatewaySecurityConstants.HEADER_USER_ID, String.valueOf(authenticatedUser.userId()));
            }
        }

        if (securityEnabled && !publicEndpoint) {
            if (authenticatedUser == null) {
                log.warn("Chặn truy cập chưa xác thực tới {} {}", method, path);
                return errorWriter.writeError(
                        exchange,
                        HttpStatus.UNAUTHORIZED,
                        "Yêu cầu đăng nhập và cung cấp JWT hợp lệ để truy cập tài nguyên này."
                );
            }

            if (matchesPrefix(path, "/api/v1/admin") && !"ADMIN".equals(authenticatedUser.role())) {
                log.warn("Từ chối quyền ADMIN cho tài khoản '{}' (vai trò={}) trên {}",
                        authenticatedUser.username(), authenticatedUser.role(), path);
                return errorWriter.writeError(
                        exchange,
                        HttpStatus.FORBIDDEN,
                        "Bạn không có quyền quản trị (ADMIN) để truy cập tài nguyên này."
                );
            }

            if (matchesPrefix(path, "/api/v1/staff")
                    && !"STAFF".equals(authenticatedUser.role())
                    && !"ADMIN".equals(authenticatedUser.role())) {
                log.warn("Từ chối quyền STAFF cho tài khoản '{}' (vai trò={}) trên {}",
                        authenticatedUser.username(), authenticatedUser.role(), path);
                return errorWriter.writeError(
                        exchange,
                        HttpStatus.FORBIDDEN,
                        "Chỉ nhân viên (STAFF) hoặc quản trị viên (ADMIN) mới được phép truy cập tài nguyên này."
                );
            }
        }

        return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    /**
     * Xác định các endpoint công khai được phép truy cập ẩn danh theo đúng hợp đồng bảo mật của các service phía sau.
     */
    boolean isPublicEndpoint(HttpMethod method, String path) {
        if (path == null) {
            return false;
        }
        if (matchesPrefix(path, "/api/v1/auth")) {
            return true;
        }
        if (HttpMethod.GET.equals(method) && (matchesPrefix(path, "/api/v1/menu")
                || matchesPrefix(path, "/api/v1/tables") || "/api/v1/orders/table-availability".equals(path))) {
            return true;
        }
        if (HttpMethod.POST.equals(method) && "/api/v1/menu/ai-recommend".equals(path)) {
            return true;
        }
        if ((HttpMethod.GET.equals(method) || HttpMethod.POST.equals(method))
                && ("/api/v1/payments/vnpay/return".equals(path) || "/api/v1/payments/vnpay/callback".equals(path))) {
            return true;
        }
        return HttpMethod.GET.equals(method) && matchesPrefix(path, "/api/v1/realtime");
    }

    private boolean matchesPrefix(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }

    private boolean startsWithBearerIgnoreCase(String value) {
        return value.length() >= BEARER_PREFIX.length()
                && value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }

    private boolean hasSuspiciousRawPath(String rawPath) {
        if (rawPath == null) {
            return false;
        }
        if (hasSuspiciousPath(rawPath)) {
            return true;
        }
        try {
            String decoded = UriUtils.decode(rawPath, StandardCharsets.UTF_8);
            return hasSuspiciousPath(decoded);
        } catch (IllegalArgumentException ex) {
            return true;
        }
    }

    private boolean hasSuspiciousPath(String path) {
        return path != null
                && (path.contains("..") || path.contains("\\") || path.contains(";") || path.indexOf('\0') >= 0);
    }
}
