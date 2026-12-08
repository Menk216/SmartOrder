package com.restaurant.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTest {

    private static final String TEST_JWT_SECRET = "DoAnJ2EE_SuperSecretKey_For_Jwt_Authentication_2026_Minimum32Bytes";

    private static HttpServer authServer;
    private static HttpServer catalogServer;
    private static HttpServer bookingServer;

    private static final AtomicInteger authHits = new AtomicInteger();
    private static final AtomicInteger catalogHits = new AtomicInteger();
    private static final AtomicInteger bookingHits = new AtomicInteger();

    @Autowired
    private WebTestClient webTestClient;

    @LocalServerPort
    private int port;

    @BeforeAll
    static void startDownstreamServers() throws IOException {
        authServer = createStubServer("auth-user-service", authHits);
        catalogServer = createStubServer("catalog-table-service", catalogHits);
        bookingServer = createStubServer("booking-order-service", bookingHits);
    }

    @AfterAll
    static void stopDownstreamServers() {
        if (authServer != null) {
            authServer.stop(0);
        }
        if (catalogServer != null) {
            catalogServer.stop(0);
        }
        if (bookingServer != null) {
            bookingServer.stop(0);
        }
    }

    @BeforeEach
    void resetHitCounters() {
        authHits.set(0);
        catalogHits.set(0);
        bookingHits.set(0);
    }

    @DynamicPropertySource
    static void configureGatewayRoutes(DynamicPropertyRegistry registry) {
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.cloud.discovery.client.simple.instances.auth-user-service[0].uri",
                () -> "http://127.0.0.1:" + authServer.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[0].uri",
                () -> "http://127.0.0.1:" + catalogServer.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.booking-order-service[0].uri",
                () -> "http://127.0.0.1:" + bookingServer.getAddress().getPort());
        registry.add("JWT_SECRET", () -> TEST_JWT_SECRET);
        registry.add("REDIS_TIMEOUT", () -> "200ms");
        registry.add("REDIS_CONNECT_TIMEOUT", () -> "200ms");
        registry.add("GATEWAY_RATE_LIMIT_REPLENISH", () -> "200");
        registry.add("GATEWAY_RATE_LIMIT_BURST", () -> "400");
        registry.add("GATEWAY_RATE_LIMIT_AUTH_REPLENISH", () -> "100");
        registry.add("GATEWAY_RATE_LIMIT_AUTH_BURST", () -> "200");
        registry.add("GATEWAY_RATE_LIMIT_AI_REPLENISH", () -> "100");
        registry.add("GATEWAY_RATE_LIMIT_AI_BURST", () -> "200");
    }

    private static HttpServer createStubServer(String serviceName, AtomicInteger hitCounter) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> handleStubRequest(exchange, serviceName, hitCounter));
        server.start();
        return server;
    }

    private static void handleStubRequest(HttpExchange exchange, String serviceName, AtomicInteger hitCounter) throws IOException {
        hitCounter.incrementAndGet();
        String path = exchange.getRequestURI().getRawPath();
        String method = exchange.getRequestMethod();
        String correlationId = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
        String authUserId = exchange.getRequestHeaders().getFirst("X-Auth-User-Id");
        String authUsername = exchange.getRequestHeaders().getFirst("X-Auth-Username");
        String authRole = exchange.getRequestHeaders().getFirst("X-Auth-Role");
        String authHeader = exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        // Giả lập downstream service cũng trả header CORS để kiểm chứng DedupeResponseHeader tại Gateway
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "http://localhost:5173");
        exchange.getResponseHeaders().add("Access-Control-Allow-Credentials", "true");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");

        String json = String.format(
                "{\"service\":\"%s\",\"method\":\"%s\",\"path\":\"%s\",\"correlationId\":\"%s\","
                        + "\"authUserId\":\"%s\",\"authUsername\":\"%s\",\"authRole\":\"%s\",\"hasBearer\":%s}",
                serviceName,
                method,
                path,
                correlationId != null ? correlationId : "",
                authUserId != null ? authUserId : "",
                authUsername != null ? authUsername : "",
                authRole != null ? authRole : "",
                authHeader != null && authHeader.startsWith("Bearer ")
        );
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static String createJwt(String secret, String username, Long userId, String role, long ttlMillis) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMillis))
                .signWith(key)
                .compact();
    }

    private String customerToken() {
        return createJwt(TEST_JWT_SECRET, "khach1", 101L, "CUSTOMER", 60_000L);
    }

    private String staffToken() {
        return createJwt(TEST_JWT_SECRET, "nhanvien1", 201L, "STAFF", 60_000L);
    }

    private String adminToken() {
        return createJwt(TEST_JWT_SECRET, "quanly1", 1L, "ADMIN", 60_000L);
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Auth & User tới auth-user-service với JWT hợp lệ")
    void routesAuthRequestsToAuthService() {
        webTestClient.post()
                .uri("/api/v1/auth/login")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.service").isEqualTo("auth-user-service")
                .jsonPath("$.path").isEqualTo("/api/v1/auth/login");

        webTestClient.get()
                .uri("/api/v1/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("auth-user-service")
                .jsonPath("$.authUsername").isEqualTo("khach1")
                .jsonPath("$.authRole").isEqualTo("CUSTOMER")
                .jsonPath("$.authUserId").isEqualTo("101")
                .jsonPath("$.hasBearer").isEqualTo(true);

        webTestClient.get()
                .uri("/api/v1/admin/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("auth-user-service")
                .jsonPath("$.authRole").isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Menu, Bàn và Nhân viên bàn tới catalog-table-service")
    void routesCatalogRequestsToCatalogService() {
        for (String path : List.of("/api/v1/menu", "/api/v1/menu/categories", "/api/v1/tables")) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().exists("X-Correlation-Id")
                    .expectBody()
                    .jsonPath("$.service").isEqualTo("catalog-table-service")
                    .jsonPath("$.path").isEqualTo(path);
        }

        webTestClient.post()
                .uri("/api/v1/menu/ai-recommend")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("catalog-table-service");

        webTestClient.get()
                .uri("/api/v1/admin/menu")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("catalog-table-service");

        webTestClient.patch()
                .uri("/api/v1/staff/tables/1/status")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("catalog-table-service")
                .jsonPath("$.authRole").isEqualTo("STAFF");
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Đơn hàng, Thanh toán và Thống kê tới booking-order-service")
    void routesBookingRequestsToBookingService() {
        webTestClient.get()
                .uri("/api/v1/orders/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("booking-order-service");

        webTestClient.post()
                .uri("/api/v1/payments/vnpay/create-url")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("booking-order-service");

        webTestClient.get()
                .uri("/api/v1/payments/vnpay/return")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("booking-order-service");

        webTestClient.get()
                .uri("/api/v1/staff/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("booking-order-service");

        webTestClient.get()
                .uri("/api/v1/admin/statistics/revenue")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("booking-order-service");
    }

    @Test
    @DisplayName("Chặn sớm tại Gateway với 401 khi thiếu hoặc sai JWT mà không gọi xuống downstream")
    void blocksMissingOrInvalidJwtAtGatewayEdge() {
        List<String> protectedGetPaths = List.of(
                "/api/v1/users/me",
                "/api/v1/orders/my",
                "/api/v1/staff/orders",
                "/api/v1/admin/users"
        );
        for (String path : protectedGetPaths) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isUnauthorized()
                    .expectHeader().exists("X-Correlation-Id")
                    .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(401)
                    .jsonPath("$.path").isEqualTo(path)
                    .jsonPath("$.message").isNotEmpty();
        }

        // POST vào /api/v1/menu không có token cũng phải bị chặn 401 (chỉ GET mới công khai)
        webTestClient.post()
                .uri("/api/v1/menu")
                .exchange()
                .expectStatus().isUnauthorized();

        // Token hết hạn
        String expiredToken = createJwt(TEST_JWT_SECRET, "khach1", 101L, "CUSTOMER", -10_000L);
        webTestClient.get()
                .uri("/api/v1/orders/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401);

        // Token ký bằng khóa khác
        String wrongSigToken = createJwt("WrongSecretKey_ForTesting_GatewaySecurity_2026_Min32Bytes", "admin", 1L, "ADMIN", 60_000L);
        webTestClient.get()
                .uri("/api/v1/admin/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongSigToken)
                .exchange()
                .expectStatus().isUnauthorized();

        // Token nội bộ bị từ chối ở biên công khai
        String internalToken = createJwt(TEST_JWT_SECRET, "booking", 1L, "INTERNAL_BOOKING", 60_000L);
        webTestClient.get()
                .uri("/api/v1/orders/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + internalToken)
                .exchange()
                .expectStatus().isUnauthorized();

        assertEquals(0, authHits.get());
        assertEquals(0, catalogHits.get());
        assertEquals(0, bookingHits.get());
    }

    @Test
    @DisplayName("Chặn sớm tại Gateway với 403 khi vai trò JWT không đủ quyền và gỡ bỏ header X-Auth-* giả mạo")
    void enforcesRoleAtGatewayEdgeAndStripsSpoofedHeaders() {
        webTestClient.get()
                .uri("/api/v1/staff/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken())
                .header("X-Auth-Role", "ADMIN")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.path").isEqualTo("/api/v1/staff/orders");

        webTestClient.get()
                .uri("/api/v1/admin/statistics/revenue")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken())
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403);

        assertEquals(0, bookingHits.get());

        // Gửi X-Auth-Role giả mạo trên route hợp lệ của CUSTOMER -> Gateway phải ghi đè bằng vai trò thực từ JWT
        webTestClient.get()
                .uri("/api/v1/orders/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken())
                .header("X-Auth-Role", "ADMIN")
                .header("X-Auth-User-Id", "999")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.authRole").isEqualTo("CUSTOMER")
                .jsonPath("$.authUserId").isEqualTo("101");
    }

    @Test
    @DisplayName("Endpoint công khai vẫn hoạt động ngay cả khi trình duyệt gửi kèm JWT cũ hết hạn")
    void allowsPublicEndpointsEvenWithStaleBearerToken() {
        String expiredToken = createJwt(TEST_JWT_SECRET, "khach1", 101L, "CUSTOMER", -10_000L);
        webTestClient.get()
                .uri("/api/v1/menu")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .header("X-Auth-Role", "ADMIN")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo("catalog-table-service")
                .jsonPath("$.authRole").isEqualTo("");
    }

    @Test
    @DisplayName("Chặn đường dẫn nội bộ /api/v1/internal/** và biến thể percent-encoding với mã 403 Forbidden")
    void blocksInternalEndpointsWith403() {
        webTestClient.patch()
                .uri("/api/v1/internal/tables/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"status\":\"OCCUPIED\"}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().exists("X-Correlation-Id")
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.path").isEqualTo("/api/v1/internal/tables/1/status")
                .jsonPath("$.message").isNotEmpty();

        webTestClient.get()
                .uri(URI.create("http://localhost:" + port + "/api/v1/%69nternal/tables/1/status"))
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403);
    }

    @Test
    @DisplayName("Chặn đường dẫn điều hướng bất thường chứa '..' và biến thể mã hóa '%2e%2e'")
    void blocksPathTraversalAttempt() {
        for (String suspiciousPath : List.of("/api/v1/menu/../admin/users", "/api/v1/menu/%2e%2e/admin/users")) {
            webTestClient.get()
                    .uri(URI.create("http://localhost:" + port + suspiciousPath))
                    .exchange()
                    .expectStatus().isForbidden()
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(403);
        }
        assertEquals(0, authHits.get());
        assertEquals(0, catalogHits.get());
    }

    @Test
    @DisplayName("Chuẩn hóa tiền tố bearer viết thường thành Bearer khi chuyển tiếp xuống downstream")
    void normalizesLowercaseBearerPrefix() {
        webTestClient.get()
                .uri("/api/v1/orders/my")
                .header(HttpHeaders.AUTHORIZATION, "bearer " + customerToken())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.authUsername").isEqualTo("khach1")
                .jsonPath("$.hasBearer").isEqualTo(true);
    }

    @Test
    @DisplayName("Giữ nguyên X-Correlation-Id nếu client đã gửi và tự sinh nếu thiếu")
    void preservesOrGeneratesCorrelationId() {
        String customCorrelationId = "req-smartorder-12345";
        webTestClient.get()
                .uri("/api/v1/menu")
                .header("X-Correlation-Id", customCorrelationId)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Correlation-Id", customCorrelationId)
                .expectBody()
                .jsonPath("$.correlationId").isEqualTo(customCorrelationId);
    }

    @Test
    @DisplayName("Loại bỏ trùng lặp header CORS Access-Control-Allow-Origin khi downstream cũng trả CORS")
    void deduplicatesCorsHeaders() {
        webTestClient.get()
                .uri("/api/v1/menu")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().value(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, value -> assertNotNull(value))
                .expectHeader().values(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, values ->
                        assertEquals(1, values.size(), "Header Access-Control-Allow-Origin không được phép lặp lại"));
    }

    @Test
    @DisplayName("Trả về 404 Not Found dạng JSON chuẩn hóa khi đường dẫn không khớp route nào")
    void returnsNormalized404ForUnknownPath() {
        webTestClient.get()
                .uri("/api/v1/unknown-endpoint")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.path").isEqualTo("/api/v1/unknown-endpoint");
    }

    @Test
    @DisplayName("Endpoint kiểm tra sức khỏe /actuator/health trả về trạng thái UP")
    void actuatorHealthIsUp() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @DisplayName("Giới hạn tần suất request tại Gateway (Rate Limiting)")
    class RateLimitingTests {

        @Autowired
        private WebTestClient rateLimitClient;

        @DynamicPropertySource
        static void configureStrictRateLimit(DynamicPropertyRegistry registry) {
            registry.add("GATEWAY_RATE_LIMIT_AI_REPLENISH", () -> "1");
            registry.add("GATEWAY_RATE_LIMIT_AI_BURST", () -> "2");
            registry.add("GATEWAY_TRUST_FORWARDED_HEADERS", () -> "true");
            registry.add("REDIS_TIMEOUT", () -> "100ms");
            registry.add("REDIS_CONNECT_TIMEOUT", () -> "100ms");
        }

        @Test
        @DisplayName("Trả về 429 Too Many Requests dạng JSON và gắn header X-RateLimit-* khi vượt ngưỡng burst")
        void returns429JsonWhenBurstExceeded() {
            catalogHits.set(0);
            String clientIp = "203.0.113.77";

            rateLimitClient.post()
                    .uri("/api/v1/menu/ai-recommend")
                    .header("X-Forwarded-For", clientIp)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().valueEquals("X-RateLimit-Burst-Capacity", "2");

            rateLimitClient.post()
                    .uri("/api/v1/menu/ai-recommend")
                    .header("X-Forwarded-For", clientIp)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().valueEquals("X-RateLimit-Remaining", "0");

            rateLimitClient.post()
                    .uri("/api/v1/menu/ai-recommend")
                    .header("X-Forwarded-For", clientIp)
                    .exchange()
                    .expectStatus().isEqualTo(429)
                    .expectHeader().exists("X-Correlation-Id")
                    .expectHeader().valueEquals("X-RateLimit-Remaining", "0")
                    .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(429)
                    .jsonPath("$.error").isEqualTo("Too Many Requests")
                    .jsonPath("$.path").isEqualTo("/api/v1/menu/ai-recommend")
                    .jsonPath("$.message").isNotEmpty();

            assertEquals(2, catalogHits.get(), "Yêu cầu vượt ngưỡng 429 không được chuyển xuống downstream");
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @DisplayName("Khi dịch vụ đích không khả dụng")
    class DownstreamUnavailableTests {

        @Autowired
        private WebTestClient nestedWebClient;

        @DynamicPropertySource
        static void configureClosedDownstreamPort(DynamicPropertyRegistry registry) throws IOException {
            int closedPort;
            try (ServerSocket socket = new ServerSocket(0)) {
                closedPort = socket.getLocalPort();
            }
            registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[0].uri",
                    () -> "http://127.0.0.1:" + closedPort);
        }

        @Test
        @DisplayName("Trả về 503 Service Unavailable dạng JSON khi không thể kết nối dịch vụ đích")
        void returns503WhenDownstreamUnavailable() {
            nestedWebClient.get()
                    .uri("/api/v1/menu")
                    .exchange()
                    .expectStatus().isEqualTo(503)
                    .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(503)
                    .jsonPath("$.path").isEqualTo("/api/v1/menu")
                    .jsonPath("$.message").isNotEmpty();
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
    @DisplayName("Cân bằng tải nhiều instance qua lb:// và ngắt mạch Circuit Breaker")
    class LoadBalancerAndCircuitBreakerTests {

        private static HttpServer catalogInstance1;
        private static HttpServer catalogInstance2;
        private static HttpServer failingAuthServer;

        private static final AtomicInteger instance1Hits = new AtomicInteger();
        private static final AtomicInteger instance2Hits = new AtomicInteger();
        private static final AtomicInteger failingAuthHits = new AtomicInteger();

        @Autowired
        private WebTestClient lbWebClient;

        @BeforeAll
        static void startMultiInstances() throws IOException {
            catalogInstance1 = createStubServer("catalog-instance-1", instance1Hits);
            catalogInstance2 = createStubServer("catalog-instance-2", instance2Hits);
            failingAuthServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            failingAuthServer.createContext("/", exchange -> {
                failingAuthHits.incrementAndGet();
                byte[] body = "{\"status\":503}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(503, body.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(body);
                }
            });
            failingAuthServer.start();
        }

        @AfterAll
        static void stopMultiInstances() {
            if (catalogInstance1 != null) {
                catalogInstance1.stop(0);
            }
            if (catalogInstance2 != null) {
                catalogInstance2.stop(0);
            }
            if (failingAuthServer != null) {
                failingAuthServer.stop(0);
            }
        }

        @DynamicPropertySource
        static void configureMultiInstanceRoutes(DynamicPropertyRegistry registry) {
            registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[0].uri",
                    () -> "http://127.0.0.1:" + catalogInstance1.getAddress().getPort());
            registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[1].uri",
                    () -> "http://127.0.0.1:" + catalogInstance2.getAddress().getPort());
            registry.add("spring.cloud.discovery.client.simple.instances.auth-user-service[0].uri",
                    () -> "http://127.0.0.1:" + failingAuthServer.getAddress().getPort());
            registry.add("GATEWAY_CB_MIN_CALLS", () -> "3");
            registry.add("GATEWAY_CB_SLIDING_WINDOW_SIZE", () -> "4");
            registry.add("GATEWAY_CB_FAILURE_RATE", () -> "50");
            registry.add("GATEWAY_CB_WAIT_OPEN", () -> "30s");
        }

        @Test
        @DisplayName("Phân phối tải đều qua nhiều instance của catalog-table-service")
        void loadBalancesAcrossMultipleCatalogInstances() {
            instance1Hits.set(0);
            instance2Hits.set(0);

            for (int i = 0; i < 4; i++) {
                lbWebClient.get()
                        .uri("/api/v1/menu")
                        .exchange()
                        .expectStatus().isOk();
            }

            assertTrue(instance1Hits.get() >= 1, "Instance 1 phải nhận được request từ LoadBalancer");
            assertTrue(instance2Hits.get() >= 1, "Instance 2 phải nhận được request từ LoadBalancer");
            assertEquals(4, instance1Hits.get() + instance2Hits.get());
        }

        @Test
        @DisplayName("Mở Circuit Breaker sau các lỗi liên tiếp và trả fallback 503 mà không gọi downstream")
        void opensCircuitBreakerOnRepeatedFailures() {
            failingAuthHits.set(0);

            // 3 request lỗi 503 vượt ngưỡng minimumNumberOfCalls=3 -> chuyển sang trạng thái OPEN
            for (int i = 0; i < 3; i++) {
                lbWebClient.post()
                        .uri("/api/v1/auth/login")
                        .exchange()
                        .expectStatus().isEqualTo(503)
                        .expectBody()
                        .jsonPath("$.status").isEqualTo(503)
                        .jsonPath("$.path").isEqualTo("/api/v1/auth/login");
            }
            int hitsBeforeOpen = failingAuthHits.get();
            assertEquals(3, hitsBeforeOpen);

            // Request thứ 4 bị Circuit Breaker chặn ngay tại Gateway, không gọi xuống downstream
            lbWebClient.post()
                    .uri("/api/v1/auth/login")
                    .exchange()
                    .expectStatus().isEqualTo(503)
                    .expectBody()
                    .jsonPath("$.status").isEqualTo(503)
                    .jsonPath("$.path").isEqualTo("/api/v1/auth/login")
                    .jsonPath("$.message").value(msg -> assertTrue(msg.toString().contains("Circuit Breaker OPEN")));

            assertEquals(hitsBeforeOpen, failingAuthHits.get(),
                    "Khi Circuit Breaker đang OPEN không được phép chuyển tiếp request xuống downstream");
        }
    }
}
