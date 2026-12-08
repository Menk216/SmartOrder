package com.restaurant.booking.client;

import com.restaurant.booking.exception.CatalogServiceUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class CatalogTableClientResilienceTest {

    private static HttpServer instance1;
    private static HttpServer instance2;

    private static final AtomicInteger instance1Hits = new AtomicInteger();
    private static final AtomicInteger instance2Hits = new AtomicInteger();
    private static final AtomicBoolean simulateOutage = new AtomicBoolean(false);
    private static final AtomicBoolean simulateNotFound = new AtomicBoolean(false);

    @Autowired
    private CatalogTableClient catalogTableClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeAll
    static void startCatalogStubs() throws IOException {
        instance1 = createCatalogStub(instance1Hits);
        instance2 = createCatalogStub(instance2Hits);
    }

    @AfterAll
    static void stopCatalogStubs() {
        if (instance1 != null) {
            instance1.stop(0);
        }
        if (instance2 != null) {
            instance2.stop(0);
        }
    }

    @DynamicPropertySource
    static void configureDiscoveryAndCircuitBreaker(DynamicPropertyRegistry registry) {
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[0].uri",
                () -> "http://127.0.0.1:" + instance1.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.catalog-table-service[1].uri",
                () -> "http://127.0.0.1:" + instance2.getAddress().getPort());
        registry.add("CB_CATALOG_MIN_CALLS", () -> "3");
        registry.add("CB_CATALOG_SLIDING_WINDOW_SIZE", () -> "4");
        registry.add("CB_CATALOG_FAILURE_RATE", () -> "50");
        registry.add("CB_CATALOG_WAIT_OPEN", () -> "30s");
        registry.add("CB_CATALOG_TIMEOUT", () -> "2s");
    }

    private static HttpServer createCatalogStub(AtomicInteger hitCounter) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> handleRequest(exchange, hitCounter));
        server.start();
        return server;
    }

    private static void handleRequest(HttpExchange exchange, AtomicInteger hitCounter) throws IOException {
        hitCounter.incrementAndGet();
        String path = exchange.getRequestURI().getRawPath();

        if (simulateOutage.get()) {
            sendJson(exchange, 503, "{\"status\":503,\"message\":\"Catalog overloaded\"}");
            return;
        }
        if (simulateNotFound.get()) {
            sendJson(exchange, 404, "{\"status\":404,\"message\":\"Not found\"}");
            return;
        }

        if (path.startsWith("/api/v1/menu/")) {
            sendJson(exchange, 200, "{\"id\":10,\"name\":\"Phở Bò\",\"price\":65000,\"status\":\"AVAILABLE\"}");
        } else if (path.startsWith("/api/v1/tables/")) {
            sendJson(exchange, 200, "{\"id\":2,\"tableNumber\":\"B02\",\"capacity\":4,\"area\":\"Tầng 1\",\"status\":\"AVAILABLE\"}");
        } else if (path.startsWith("/api/v1/internal/tables/")) {
            sendJson(exchange, 200, "{\"id\":2,\"status\":\"RESERVED\"}");
        } else {
            sendJson(exchange, 404, "{}");
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    @BeforeEach
    void resetState() {
        simulateOutage.set(false);
        simulateNotFound.set(false);
        instance1Hits.set(0);
        instance2Hits.set(0);
        circuitBreakerRegistry.circuitBreaker(CatalogTableClient.CATALOG_CIRCUIT_BREAKER).reset();
    }

    @Test
    @DisplayName("RestClient với @LoadBalanced phân phối lời gọi qua nhiều instance của catalog-table-service")
    void loadBalancesRestClientAcrossCatalogInstances() {
        for (int i = 0; i < 4; i++) {
            CatalogTableClient.MenuItemInfo item = catalogTableClient.getMenuItem(10L);
            assertEquals("Phở Bò", item.getName());
        }

        assertTrue(instance1Hits.get() >= 1, "Instance 1 phải nhận được request từ LoadBalanced RestClient");
        assertTrue(instance2Hits.get() >= 1, "Instance 2 phải nhận được request từ LoadBalanced RestClient");
        assertEquals(4, instance1Hits.get() + instance2Hits.get());
    }

    @Test
    @DisplayName("Cập nhật trạng thái bàn qua HTTP PATCH thành công khi Circuit Breaker đang CLOSED")
    void updatesTableStatusViaPatchWhenClosed() {
        assertTrue(catalogTableClient.updateTableStatus(2L, "RESERVED"));
        assertEquals(CircuitBreaker.State.CLOSED,
                circuitBreakerRegistry.circuitBreaker(CatalogTableClient.CATALOG_CIRCUIT_BREAKER).getState());
    }

    @Test
    @DisplayName("Lỗi 404 Not Found ném IllegalArgumentException và không làm mở Circuit Breaker")
    void client404DoesNotTripCircuitBreaker() {
        simulateNotFound.set(true);

        for (int i = 0; i < 5; i++) {
            assertThrows(IllegalArgumentException.class, () -> catalogTableClient.getMenuItem(999L));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker(CatalogTableClient.CATALOG_CIRCUIT_BREAKER);
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }

    @Test
    @DisplayName("Lỗi hạ tầng liên tiếp mở Circuit Breaker và kích hoạt fallback nhanh")
    void opensCircuitBreakerOnOutageAndExecutesFallback() {
        simulateOutage.set(true);

        // 3 lần lỗi 503 vượt ngưỡng minimumNumberOfCalls=3 -> Circuit Breaker chuyển OPEN
        for (int i = 0; i < 3; i++) {
            assertThrows(CatalogServiceUnavailableException.class, () -> catalogTableClient.getTable(2L));
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker(CatalogTableClient.CATALOG_CIRCUIT_BREAKER);
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        int totalHitsBeforeOpen = instance1Hits.get() + instance2Hits.get();

        // Khi OPEN, lời gọi tiếp theo phải fail-fast qua fallback mà không gọi xuống HTTP server
        CatalogServiceUnavailableException openEx = assertThrows(
                CatalogServiceUnavailableException.class,
                () -> catalogTableClient.getMenuItem(10L)
        );
        assertInstanceOf(CallNotPermittedException.class, openEx.getCause());
        assertFalse(catalogTableClient.updateTableStatus(2L, "RESERVED"));
        assertEquals(totalHitsBeforeOpen, instance1Hits.get() + instance2Hits.get());
    }
}
