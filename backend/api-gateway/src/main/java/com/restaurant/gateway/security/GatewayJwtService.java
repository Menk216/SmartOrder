package com.restaurant.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * Dịch vụ phân tích và xác thực chữ ký, thời hạn và quyền hạn của JWT tại biên API Gateway.
 */
@Service
public class GatewayJwtService {

    private static final Set<String> ALLOWED_USER_ROLES = Set.of("CUSTOMER", "STAFF", "ADMIN");

    private final JwtParser jwtParser;

    public GatewayJwtService(@Value("${jwt.secret}") String secret) {
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("Cấu hình jwt.secret không được để trống trên API Gateway.");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.jwtParser = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(keyBytes))
                .build();
    }

    /**
     * Xác thực chữ ký HMAC, thời hạn và trích xuất thông tin người dùng từ chuỗi JWT.
     */
    public GatewayAuthenticatedUser parseAndValidate(String token) {
        if (!StringUtils.hasText(token)) {
            throw new JwtException("JWT token không được để trống.");
        }

        Claims claims = jwtParser.parseSignedClaims(token).getPayload();
        String username = claims.getSubject();
        if (!StringUtils.hasText(username)) {
            throw new JwtException("JWT token thiếu thông tin định danh subject.");
        }

        Object rawRole = claims.get("role");
        if (!(rawRole instanceof String roleString) || !StringUtils.hasText(roleString)) {
            throw new JwtException("JWT token thiếu thông tin vai trò.");
        }

        String normalizedRole = roleString.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_USER_ROLES.contains(normalizedRole)) {
            throw new JwtException("Vai trò trong JWT token không hợp lệ cho truy cập công khai.");
        }

        Object rawUserId = claims.get("userId");
        Long userId = rawUserId instanceof Number number ? number.longValue() : null;

        return new GatewayAuthenticatedUser(userId, username.trim(), normalizedRole);
    }
}
