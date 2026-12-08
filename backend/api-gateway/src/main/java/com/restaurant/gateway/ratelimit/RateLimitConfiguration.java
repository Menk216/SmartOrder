package com.restaurant.gateway.ratelimit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.support.ConfigurationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;

/**
 * Cấu hình bean Redis Rate Limiter cho Spring Cloud Gateway.
 */
@Configuration
public class RateLimitConfiguration {

    @Bean
    @Primary
    public ResilientRedisRateLimiter redisRateLimiter(
            ReactiveStringRedisTemplate redisTemplate,
            @Qualifier(RedisRateLimiter.REDIS_SCRIPT_NAME) RedisScript<List<Long>> script,
            ConfigurationService configurationService,
            @Value("${gateway.rate-limit.enabled:true}") boolean rateLimitEnabled,
            @Value("${gateway.rate-limit.redis-retry-interval:15s}") Duration redisRetryInterval
    ) {
        return new ResilientRedisRateLimiter(
                redisTemplate,
                script,
                configurationService,
                rateLimitEnabled,
                redisRetryInterval
        );
    }
}
