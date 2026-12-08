package com.restaurant.gateway.ratelimit;

import com.restaurant.gateway.security.GatewayAuthenticatedUser;
import com.restaurant.gateway.security.GatewaySecurityConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.net.InetSocketAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientRateLimitKeyResolverTest {

    @Test
    @DisplayName("Ưu tiên định danh user:<id> khi yêu cầu đã được xác thực JWT")
    void resolvesAuthenticatedUserKey() {
        ClientRateLimitKeyResolver resolver = new ClientRateLimitKeyResolver(true);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/orders/my")
                .header("X-Forwarded-For", "203.0.113.10")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getAttributes().put(
                GatewaySecurityConstants.ATTR_AUTH_USER,
                new GatewayAuthenticatedUser(7L, "customer1", "CUSTOMER")
        );

        String resolved = resolver.resolve(exchange).block();

        assertEquals("user:7", resolved);
    }

    @Test
    @DisplayName("Lấy IP hợp lệ cuối cùng từ X-Forwarded-For để chống giả mạo đầu chuỗi khi tin cậy proxy")
    void resolvesRightmostForwardedIpForAnonymousRequest() {
        ClientRateLimitKeyResolver resolver = new ClientRateLimitKeyResolver(true);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/menu")
                .header("X-Forwarded-For", "203.0.113.99, 198.51.100.24")
                .remoteAddress(new InetSocketAddress("127.0.0.1", 54321))
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        String resolved = resolver.resolve(exchange).block();

        assertEquals("ip:198.51.100.24", resolved);
    }

    @Test
    @DisplayName("Hỗ trợ định dạng IPv6 hợp lệ trong X-Forwarded-For")
    void resolvesValidIpv6ForwardedAddress() {
        ClientRateLimitKeyResolver resolver = new ClientRateLimitKeyResolver(true);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/menu")
                .header("X-Forwarded-For", "2001:db8::1")
                .remoteAddress(new InetSocketAddress("127.0.0.1", 54321))
                .build();

        String resolved = resolver.resolve(MockServerWebExchange.from(request)).block();

        assertEquals("ip:2001:db8:0:0:0:0:0:1", resolved);
    }

    @Test
    @DisplayName("Bỏ qua header giả mạo, sai cú pháp IP hoặc khi không tin cậy proxy và dùng remoteAddress")
    void ignoresSpoofedOrMalformedForwardedHeaders() {
        ClientRateLimitKeyResolver untrustedResolver = new ClientRateLimitKeyResolver(false);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/auth/login")
                .header("X-Forwarded-For", "203.0.113.99")
                .remoteAddress(new InetSocketAddress("192.168.1.50", 40000))
                .build();

        assertEquals("ip:192.168.1.50", untrustedResolver.resolve(MockServerWebExchange.from(request)).block());

        ClientRateLimitKeyResolver trustedResolver = new ClientRateLimitKeyResolver(true);
        for (String invalidValue : List.of("invalid host;drop", "abcdef", "::::", "999.999.999.999")) {
            MockServerHttpRequest malformedHeaderRequest = MockServerHttpRequest.get("/api/v1/auth/login")
                    .header("X-Forwarded-For", invalidValue)
                    .remoteAddress(new InetSocketAddress("192.168.1.51", 40001))
                    .build();

            assertEquals("ip:192.168.1.51",
                    trustedResolver.resolve(MockServerWebExchange.from(malformedHeaderRequest)).block());
        }
    }
}
