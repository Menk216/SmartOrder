package com.restaurant.catalog.config;

import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

/**
 * Kích hoạt Spring Cache Abstraction và gắn bộ xử lý lỗi Redis an toàn.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    @Override
    public CacheErrorHandler errorHandler() {
        return new ResilientRedisCacheErrorHandler();
    }
}
