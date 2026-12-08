package com.restaurant.gateway.ratelimit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.support.ConfigurationService;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bộ giới hạn tần suất Redis Rate Limiter có cơ chế chịu lỗi (Resilient).
 * Sử dụng Redis Lua Token Bucket khi Redis sẵn sàng, và tự động chuyển sang Token Bucket cục bộ trong bộ nhớ
 * với cơ chế thăm dò đơn luồng theo chu kỳ khi Redis mất kết nối để không làm gián đoạn hệ thống.
 */
@Slf4j
public class ResilientRedisRateLimiter extends RedisRateLimiter {

    private static final int DEFAULT_REPLENISH_RATE = 30;
    private static final int DEFAULT_BURST_CAPACITY = 60;
    private static final int DEFAULT_REQUESTED_TOKENS = 1;
    private static final int MAX_LOCAL_BUCKETS = 10_000;
    private static final int EVICTION_BATCH_SIZE = 2_500;

    private final boolean enabled;
    private final long redisRetryIntervalNanos;
    private final AtomicLong redisRetryAfterNanos = new AtomicLong(0L);
    private final AtomicBoolean probeInFlight = new AtomicBoolean(false);
    private final ConcurrentHashMap<String, LocalTokenBucket> localBuckets = new ConcurrentHashMap<>();

    public ResilientRedisRateLimiter(
            ReactiveStringRedisTemplate redisTemplate,
            RedisScript<List<Long>> script,
            ConfigurationService configurationService,
            boolean enabled,
            Duration redisRetryInterval
    ) {
        super(redisTemplate, script, configurationService);
        this.enabled = enabled;
        Duration effectiveRetryInterval = Objects.requireNonNullElse(redisRetryInterval, Duration.ofSeconds(15));
        this.redisRetryIntervalNanos = Math.max(0L, effectiveRetryInterval.toNanos());
    }

    @Override
    public Mono<Response> isAllowed(String routeId, String id) {
        if (!enabled) {
            return Mono.just(new Response(true, Map.of()));
        }

        long retryAt = redisRetryAfterNanos.get();
        if (retryAt != 0L) {
            if ((System.nanoTime() - retryAt) < 0L || !probeInFlight.compareAndSet(false, true)) {
                return Mono.just(evaluateLocalFallback(routeId, id));
            }
        }

        return super.isAllowed(routeId, id)
                .map(response -> {
                    String remaining = response.getHeaders().get(REMAINING_HEADER);
                    if ("-1".equals(remaining)) {
                        markRedisUnavailable();
                        return evaluateLocalFallback(routeId, id);
                    }
                    markRedisHealthy();
                    return response;
                })
                .onErrorResume(ex -> {
                    markRedisUnavailable();
                    return Mono.just(evaluateLocalFallback(routeId, id));
                })
                .doFinally(signalType -> probeInFlight.set(false));
    }

    private void markRedisHealthy() {
        long previous = redisRetryAfterNanos.getAndSet(0L);
        if (previous != 0L) {
            localBuckets.clear();
            log.info("Kết nối Redis Rate Limiter đã phục hồi bình thường.");
        }
    }

    private void markRedisUnavailable() {
        long nowNanos = System.nanoTime();
        long previous = redisRetryAfterNanos.get();
        if (previous == 0L || (nowNanos - previous) >= 0L) {
            long nextRetryAt = nowNanos + redisRetryIntervalNanos;
            if (nextRetryAt == 0L) {
                nextRetryAt = 1L;
            }
            if (redisRetryAfterNanos.compareAndSet(previous, nextRetryAt)) {
                log.warn("Redis Rate Limiter tạm thời không khả dụng. Kích hoạt bộ giới hạn tần suất cục bộ trong {} ms.",
                        redisRetryIntervalNanos / 1_000_000L);
            }
        }
    }

    private Response evaluateLocalFallback(String routeId, String key) {
        Config config = resolveEffectiveConfig(routeId);
        if (config.getBurstCapacity() <= 0) {
            return new Response(false, getHeaders(config, 0L));
        }

        if (localBuckets.size() >= MAX_LOCAL_BUCKETS) {
            evictStaleBuckets();
        }

        String bucketKey = (routeId != null ? routeId : "default") + ":" + key;
        LocalTokenBucket bucket = localBuckets.computeIfAbsent(
                bucketKey,
                ignored -> new LocalTokenBucket(config.getBurstCapacity())
        );

        long remaining = bucket.tryConsume(
                config.getReplenishRate(),
                config.getBurstCapacity(),
                config.getRequestedTokens()
        );
        boolean allowed = remaining >= 0;
        long headerRemaining = Math.max(0L, remaining);
        return new Response(allowed, getHeaders(config, headerRemaining));
    }

    private Config resolveEffectiveConfig(String routeId) {
        Config configured = routeId != null ? getConfig().get(routeId) : null;
        if (configured != null) {
            return configured;
        }
        return new Config()
                .setReplenishRate(DEFAULT_REPLENISH_RATE)
                .setBurstCapacity(DEFAULT_BURST_CAPACITY)
                .setRequestedTokens(DEFAULT_REQUESTED_TOKENS);
    }

    private void evictStaleBuckets() {
        long staleCutoffNanos = System.nanoTime() - Duration.ofMinutes(5).toNanos();
        localBuckets.entrySet().removeIf(entry -> (entry.getValue().lastTouchedNanos - staleCutoffNanos) < 0L);
        if (localBuckets.size() >= MAX_LOCAL_BUCKETS) {
            localBuckets.entrySet().stream()
                    .sorted(Comparator.comparingLong(e -> e.getValue().lastTouchedNanos))
                    .limit(EVICTION_BATCH_SIZE)
                    .map(Map.Entry::getKey)
                    .toList()
                    .forEach(localBuckets::remove);
        }
    }

    private static final class LocalTokenBucket {
        private double tokens;
        private long lastRefillNanos;
        private volatile long lastTouchedNanos;

        private LocalTokenBucket(int initialCapacity) {
            long now = System.nanoTime();
            this.tokens = initialCapacity;
            this.lastRefillNanos = now;
            this.lastTouchedNanos = now;
        }

        /**
         * Trả về số token còn lại (>= 0) nếu hợp lệ, hoặc -1 nếu vượt ngưỡng giới hạn.
         */
        private synchronized long tryConsume(int replenishRate, int burstCapacity, int requestedTokens) {
            long now = System.nanoTime();
            double elapsedSeconds = Math.max(0.0d, (now - lastRefillNanos) / 1_000_000_000.0d);
            double refilled = Math.min(burstCapacity, tokens + elapsedSeconds * Math.max(0, replenishRate));
            lastRefillNanos = now;
            lastTouchedNanos = now;

            int cost = Math.max(1, requestedTokens);
            if (refilled >= cost) {
                tokens = refilled - cost;
                return (long) Math.floor(tokens);
            }
            tokens = refilled;
            return -1L;
        }
    }
}
