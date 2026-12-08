package com.restaurant.gateway.ratelimit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.support.ConfigurationService;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Flux;

import org.mockito.ArgumentMatchers;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResilientRedisRateLimiterTest {

    @SuppressWarnings("unchecked")
    private ResilientRedisRateLimiter createRateLimiter(
            ReactiveStringRedisTemplate redisTemplate,
            int replenishRate,
            int burstCapacity
    ) {
        RedisScript<List<Long>> script = mock(RedisScript.class);
        ConfigurationService configService = mock(ConfigurationService.class);
        ResilientRedisRateLimiter limiter = new ResilientRedisRateLimiter(
                redisTemplate,
                script,
                configService,
                true,
                Duration.ofSeconds(15)
        );
        limiter.getConfig().put("test-route", new RedisRateLimiter.Config()
                .setReplenishRate(replenishRate)
                .setBurstCapacity(burstCapacity)
                .setRequestedTokens(1));
        return limiter;
    }

    @Test
    @DisplayName("Trả về kết quả cho phép hoặc từ chối trực tiếp từ Redis Lua Script khi Redis hoạt động bình thường")
    void delegatesToRedisWhenHealthy() {
        ReactiveStringRedisTemplate redisTemplate = mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.execute(ArgumentMatchers.<RedisScript<List<Long>>>any(), anyList(), anyList()))
                .thenReturn(Flux.just(List.of(1L, 4L)))
                .thenReturn(Flux.just(List.of(0L, 0L)));

        ResilientRedisRateLimiter limiter = createRateLimiter(redisTemplate, 5, 5);

        RateLimiter.Response first = limiter.isAllowed("test-route", "user:1").block();
        assertNotNull(first);
        assertTrue(first.isAllowed());
        assertEquals("4", first.getHeaders().get(RedisRateLimiter.REMAINING_HEADER));

        RateLimiter.Response second = limiter.isAllowed("test-route", "user:1").block();
        assertNotNull(second);
        assertFalse(second.isAllowed());
        assertEquals("0", second.getHeaders().get(RedisRateLimiter.REMAINING_HEADER));
    }

    @Test
    @DisplayName("Chuyển sang Token Bucket cục bộ khi Redis mất kết nối thay vì ném lỗi 500")
    void fallsBackToLocalTokenBucketWhenRedisUnavailable() {
        ReactiveStringRedisTemplate redisTemplate = mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.execute(ArgumentMatchers.<RedisScript<List<Long>>>any(), anyList(), anyList()))
                .thenReturn(Flux.error(new RedisConnectionFailureException("Connection refused")));

        ResilientRedisRateLimiter limiter = createRateLimiter(redisTemplate, 1, 2);

        RateLimiter.Response r1 = limiter.isAllowed("test-route", "ip:10.0.0.1").block();
        RateLimiter.Response r2 = limiter.isAllowed("test-route", "ip:10.0.0.1").block();
        RateLimiter.Response r3 = limiter.isAllowed("test-route", "ip:10.0.0.1").block();

        assertNotNull(r1);
        assertNotNull(r2);
        assertNotNull(r3);
        assertTrue(r1.isAllowed());
        assertTrue(r2.isAllowed());
        assertFalse(r3.isAllowed());
        assertEquals("0", r3.getHeaders().get(RedisRateLimiter.REMAINING_HEADER));
    }
}
