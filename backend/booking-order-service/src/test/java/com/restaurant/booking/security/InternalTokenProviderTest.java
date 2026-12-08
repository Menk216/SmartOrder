package com.restaurant.booking.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InternalTokenProviderTest {

    @Test
    @DisplayName("Phát hành JWT nội bộ với khóa riêng và quyền giới hạn")
    void testGenerateServiceToken() {
        String internalSecret = UUID.randomUUID().toString();
        String userSecret = UUID.randomUUID().toString();
        InternalTokenProvider provider = new InternalTokenProvider(internalSecret, userSecret);

        String token = provider.createToken();
        var claims = new JwtTokenParser(internalSecret).parse(token);

        assertEquals("booking-order-service", claims.getSubject());
        assertEquals("INTERNAL_BOOKING", claims.get("role", String.class));
        assertTrue(claims.getExpiration().toInstant().isAfter(Instant.now()));
        assertThrows(io.jsonwebtoken.JwtException.class, () -> new JwtTokenParser(userSecret).parse(token));
    }
}
