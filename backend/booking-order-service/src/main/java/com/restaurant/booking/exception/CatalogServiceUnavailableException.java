package com.restaurant.booking.exception;

/**
 * Ngoại lệ biểu thị dịch vụ Catalog & Table Service hiện không khả dụng
 * hoặc đang bị Circuit Breaker ngắt mạch.
 */
public class CatalogServiceUnavailableException extends RuntimeException {

    public CatalogServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
