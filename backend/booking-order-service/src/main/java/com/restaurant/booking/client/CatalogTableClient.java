package com.restaurant.booking.client;

import com.restaurant.booking.exception.CatalogServiceUnavailableException;
import com.restaurant.booking.security.InternalTokenProvider;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * Client gọi API nội bộ sang Catalog & Table Service qua LoadBalancer và Resilience4j Circuit Breaker.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CatalogTableClient {

    public static final String CATALOG_CIRCUIT_BREAKER = "catalogService";

    private final RestClient catalogRestClient;
    private final InternalTokenProvider internalTokenProvider;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MenuItemInfo {
        private Long id;
        private String name;
        private BigDecimal price;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableInfo {
        private Long id;
        private String tableNumber;
        private int capacity;
        private String area;
        private String status;
    }

    public MenuItemInfo getMenuItem(Long menuItemId) {
        return circuitBreakerFactory.create(CATALOG_CIRCUIT_BREAKER).run(
                () -> {
                    try {
                        MenuItemInfo info = catalogRestClient.get()
                                .uri("/api/v1/menu/{id}", menuItemId)
                                .retrieve()
                                .body(MenuItemInfo.class);
                        if (info == null || info.getId() == null) {
                            throw new IllegalArgumentException("Không tìm thấy món ăn ID: " + menuItemId);
                        }
                        return info;
                    } catch (HttpClientErrorException ex) {
                        log.warn("Catalog Service trả về lỗi client {} cho món ăn ID {}: {}",
                                ex.getStatusCode(), menuItemId, ex.getMessage());
                        throw new IllegalArgumentException("Không tìm thấy món ăn ID: " + menuItemId, ex);
                    }
                },
                throwable -> {
                    Throwable cause = unwrapException(throwable);
                    if (cause instanceof IllegalArgumentException iae) {
                        throw iae;
                    }
                    logFallback("lấy thông tin món ăn ID " + menuItemId, cause);
                    throw new CatalogServiceUnavailableException(
                            "Dịch vụ thực đơn (Catalog Service) hiện không khả dụng hoặc đang tạm ngắt mạch. Vui lòng thử lại sau ít phút.",
                            cause
                    );
                }
        );
    }

    public TableInfo getTable(Long tableId) {
        return circuitBreakerFactory.create(CATALOG_CIRCUIT_BREAKER).run(
                () -> {
                    try {
                        TableInfo table = catalogRestClient.get()
                                .uri("/api/v1/tables/{id}", tableId)
                                .retrieve()
                                .body(TableInfo.class);
                        if (table == null || table.getId() == null) {
                            throw new IllegalArgumentException("Không tìm thấy bàn ăn ID: " + tableId);
                        }
                        return table;
                    } catch (HttpClientErrorException ex) {
                        log.warn("Catalog Service trả về lỗi client {} cho bàn ăn ID {}: {}",
                                ex.getStatusCode(), tableId, ex.getMessage());
                        throw new IllegalArgumentException("Không tìm thấy bàn ăn ID: " + tableId, ex);
                    }
                },
                throwable -> {
                    Throwable cause = unwrapException(throwable);
                    if (cause instanceof IllegalArgumentException iae) {
                        throw iae;
                    }
                    logFallback("lấy thông tin bàn ăn ID " + tableId, cause);
                    throw new CatalogServiceUnavailableException(
                            "Dịch vụ quản lý bàn ăn (Catalog Service) hiện không khả dụng hoặc đang tạm ngắt mạch. Vui lòng thử lại sau ít phút.",
                            cause
                    );
                }
        );
    }

    public List<Long> getOccupiedTableIds() {
        return circuitBreakerFactory.create(CATALOG_CIRCUIT_BREAKER).run(
                () -> {
                    TableInfo[] tables = catalogRestClient.get()
                            .uri("/api/v1/tables?status=OCCUPIED")
                            .retrieve()
                            .body(TableInfo[].class);
                    return tables == null ? List.of() : Arrays.stream(tables).map(TableInfo::getId).toList();
                },
                failure -> {
                    throw new CatalogServiceUnavailableException("Không thể tra cứu trạng thái bàn hiện tại.", failure);
                }
        );
    }

    public boolean updateTableStatus(Long tableId, String status) {
        if (tableId == null || status == null || status.isBlank()) {
            log.warn("tableId hoặc status không hợp lệ để cập nhật trạng thái bàn: id={}, status={}", tableId, status);
            return false;
        }

        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        return circuitBreakerFactory.create(CATALOG_CIRCUIT_BREAKER).run(
                () -> {
                    try {
                        catalogRestClient.patch()
                                .uri("/api/v1/internal/tables/{id}/status", tableId)
                                .headers(headers -> headers.setBearerAuth(internalTokenProvider.createToken()))
                                .body(Map.of("status", normalizedStatus))
                                .retrieve()
                                .toBodilessEntity();
                        log.info("Cập nhật thành công trạng thái bàn ID {} sang {}", tableId, normalizedStatus);
                        return true;
                    } catch (HttpClientErrorException ex) {
                        log.error("Catalog Service từ chối cập nhật trạng thái bàn ID {} ({}): {}",
                                tableId, ex.getStatusCode(), ex.getMessage());
                        throw new IllegalArgumentException("Không thể cập nhật trạng thái bàn ID: " + tableId, ex);
                    }
                },
                throwable -> {
                    Throwable cause = unwrapException(throwable);
                    if (!(cause instanceof IllegalArgumentException)) {
                        logFallback("cập nhật trạng thái bàn ID " + tableId + " sang " + normalizedStatus, cause);
                    }
                    return false;
                }
        );
    }

    private void logFallback(String action, Throwable cause) {
        if (cause instanceof CallNotPermittedException) {
            log.warn("Circuit Breaker '{}' đang ở trạng thái OPEN, từ chối gọi nhanh khi {}: {}",
                    CATALOG_CIRCUIT_BREAKER, action, cause.getMessage());
        } else {
            log.error("Lỗi kết nối tới Catalog Service khi {}, kích hoạt Circuit Breaker fallback: {}",
                    action, cause != null ? cause.getMessage() : "unknown");
        }
    }

    private Throwable unwrapException(Throwable throwable) {
        Throwable current = throwable;
        int depth = 0;
        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null
                && depth < 6) {
            current = current.getCause();
            depth++;
        }
        return current;
    }
}
