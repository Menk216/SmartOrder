package com.restaurant.catalog.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

/**
 * Bộ xử lý lỗi bộ nhớ đệm giúp hệ thống tự động quay về đọc CSDL khi Redis mất kết nối hoặc quá thời gian chờ.
 */
@Slf4j
public class ResilientRedisCacheErrorHandler implements CacheErrorHandler {

    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Không thể đọc bộ nhớ đệm '{}' với khóa '{}': {}. Hệ thống tự động truy vấn CSDL.",
                cacheName(cache), key, exception.getMessage());
    }

    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        log.warn("Không thể ghi bộ nhớ đệm '{}' với khóa '{}': {}. Bỏ qua ghi cache.",
                cacheName(cache), key, exception.getMessage());
    }

    @Override
    public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Không thể xóa mục '{}' khỏi bộ nhớ đệm '{}': {}.",
                key, cacheName(cache), exception.getMessage());
    }

    @Override
    public void handleCacheClearError(RuntimeException exception, Cache cache) {
        log.warn("Không thể xóa toàn bộ bộ nhớ đệm '{}': {}.",
                cacheName(cache), exception.getMessage());
    }

    private String cacheName(Cache cache) {
        return cache != null ? cache.getName() : "unknown";
    }
}
