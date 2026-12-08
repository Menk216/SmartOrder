package com.restaurant.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTest {

    private static HttpServer authServer;
    private static HttpServer catalogServer;
    private static HttpServer bookingServer;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeAll
    static void startDownstreamServers() throws IOException {
        authServer = createStubServer("auth-user-service");
        catalogServer = createStubServer("catalog-table-service");
        bookingServer = createStubServer("booking-order-service");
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

    @DynamicPropertySource
    static void configureGatewayRoutes(DynamicPropertyRegistry registry) {
        registry.add("AUTH_SERVICE_URL", () -> "http://localhost:" + authServer.getAddress().getPort());
        registry.add("CATALOG_SERVICE_URL", () -> "http://localhost:" + catalogServer.getAddress().getPort());
        registry.add("BOOKING_SERVICE_URL", () -> "http://localhost:" + bookingServer.getAddress().getPort());
        registry.add("BOOKING_WS_URL", () -> "ws://localhost:" + bookingServer.getAddress().getPort());
    }

    private static HttpServer createStubServer(String serviceName) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> handleStubRequest(exchange, serviceName));
        server.start();
        return server;
    }

    private static void handleStubRequest(HttpExchange exchange, String serviceName) throws IOException {
        String path = exchange.getRequestURI().getRawPath();
        String method = exchange.getRequestMethod();
        String correlationId = exchange.getRequestHeaders().getFirst("X-Correlation-Id");

        // Giả lập downstream service cũng trả header CORS để kiểm chứng DedupeResponseHeader tại Gateway
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "http://localhost:5173");
        exchange.getResponseHeaders().add("Access-Control-Allow-Credentials", "true");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");

        String json = String.format(
                "{\"service\":\"%s\",\"method\":\"%s\",\"path\":\"%s\",\"correlationId\":\"%s\"}",
                serviceName,
                method,
                path,
                correlationId != null ? correlationId : ""
        );
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Auth & User tới auth-user-service")
    void routesAuthRequestsToAuthService() {
        List<String> paths = List.of("/api/v1/auth/login", "/api/v1/users/me", "/api/v1/admin/users");
        for (String path : paths) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().exists("X-Correlation-Id")
                    .expectBody()
                    .jsonPath("$.service").isEqualTo("auth-user-service")
                    .jsonPath("$.path").isEqualTo(path);
        }
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Menu, Bàn và Nhân viên bàn tới catalog-table-service")
    void routesCatalogRequestsToCatalogService() {
        List<String> paths = List.of(
                "/api/v1/menu",
                "/api/v1/menu/categories",
                "/api/v1/tables",
                "/api/v1/admin/menu",
                "/api/v1/staff/tables/1/status"
        );
        for (String path : paths) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().exists("X-Correlation-Id")
                    .expectBody()
                    .jsonPath("$.service").isEqualTo("catalog-table-service")
                    .jsonPath("$.path").isEqualTo(path);
        }
    }

    @Test
    @DisplayName("Định tuyến các đường dẫn Đơn hàng, Thanh toán và Thống kê tới booking-order-service")
    void routesBookingRequestsToBookingService() {
        List<String> paths = List.of(
                "/api/v1/orders/my",
                "/api/v1/payments/vnpay/create-url",
                "/api/v1/staff/orders",
                "/api/v1/admin/statistics/revenue"
        );
        for (String path : paths) {
            webTestClient.get()
                    .uri(path)
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().exists("X-Correlation-Id")
                    .expectBody()
                    .jsonPath("$.service").isEqualTo("booking-order-service")
                    .jsonPath("$.path").isEqualTo(path);
        }
    }

    @Test
    @DisplayName("Chặn đường dẫn nội bộ /api/v1/internal/** với mã 403 Forbidden")
    void blocksInternalEndpointsWith403() {
        webTestClient.patch()
                .uri("/api/v1/internal/tables/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"status\":\"OCCUPIED\"}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.path").isEqualTo("/api/v1/internal/tables/1/status")
                .jsonPath("$.message").isNotEmpty();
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
            registry.add("CATALOG_SERVICE_URL", () -> "http://127.0.0.1:" + closedPort);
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
}
