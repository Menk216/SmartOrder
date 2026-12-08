package com.restaurant.gateway.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class GatewayJwtServiceTest {

    private static final String SECRET = "DoAnJ2EE_SuperSecretKey_For_Jwt_Authentication_2026_Minimum32Bytes";
    private final GatewayJwtService jwtService = new GatewayJwtService(SECRET);

    @Test
    @DisplayName("Giải mã và xác thực thành công JWT hợp lệ với userId và role")
    void parsesValidToken() {
        String token = buildToken(SECRET, "khachhang1", 42L, "customer", 60_000L);

        GatewayAuthenticatedUser user = jwtService.parseAndValidate(token);

        assertEquals(42L, user.userId());
        assertEquals("khachhang1", user.username());
        assertEquals("CUSTOMER", user.role());
        assertEquals("user:42", user.rateLimitIdentity());
    }

    @Test
    @DisplayName("Từ chối JWT đã hết hạn")
    void rejectsExpiredToken() {
        String token = buildToken(SECRET, "khachhang1", 10L, "CUSTOMER", -5_000L);

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(token));
    }

    @Test
    @DisplayName("Từ chối JWT sai chữ ký bí mật")
    void rejectsInvalidSignature() {
        String wrongSecret = "AnotherSecretKey_ThatDoesNotMatch_GatewayKey_2026_Minimum32Bytes";
        String token = buildToken(wrongSecret, "admin", 1L, "ADMIN", 60_000L);

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(token));
    }

    @Test
    @DisplayName("Từ chối JWT mang vai trò nội bộ INTERNAL_BOOKING hoặc vai trò không hợp lệ")
    void rejectsInternalOrUnknownRole() {
        String internalToken = buildToken(SECRET, "booking-service", 1L, "INTERNAL_BOOKING", 60_000L);
        String unknownRoleToken = buildToken(SECRET, "guest", 2L, "SUPERUSER", 60_000L);

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(internalToken));
        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(unknownRoleToken));
    }

    @Test
    @DisplayName("Từ chối JWT thiếu subject hoặc rỗng")
    void rejectsMissingSubjectOrBlankToken() {
        String noSubjectToken = buildToken(SECRET, null, 1L, "CUSTOMER", 60_000L);

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(noSubjectToken));
        assertThrows(JwtException.class, () -> jwtService.parseAndValidate("   "));
    }

    private String buildToken(String secret, String subject, Long userId, String role, long ttlMillis) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        long now = System.currentTimeMillis();
        var builder = Jwts.builder()
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMillis))
                .signWith(key);
        if (subject != null) {
            builder.subject(subject);
        }
        if (userId != null) {
            builder.claim("userId", userId);
        }
        if (role != null) {
            builder.claim("role", role);
        }
        return builder.compact();
    }
}
