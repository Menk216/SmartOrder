package com.restaurant.booking.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Phát hành JWT ngắn hạn cho lệnh cập nhật bàn từ Booking sang Catalog.
 */
@Component
public class InternalTokenProvider {
    private final SecretKey signingKey;

    public InternalTokenProvider(@Value("${INTERNAL_JWT_SECRET:}") String internalSecret,
                                 @Value("${jwt.secret}") String userSecret) {
        String secret = StringUtils.hasText(internalSecret) ? internalSecret : userSecret;
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createToken() {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject("booking-order-service")
                .claim("role", "INTERNAL_BOOKING")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(120)))
                .signWith(signingKey)
                .compact();
    }
}
