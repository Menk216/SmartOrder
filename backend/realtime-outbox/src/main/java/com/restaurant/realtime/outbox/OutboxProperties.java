package com.restaurant.realtime.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("realtime.outbox")
record OutboxProperties(
        @DefaultValue("20") int batchSize,
        @DefaultValue("12") int maxAttempts,
        @DefaultValue("5s") Duration confirmTimeout,
        @DefaultValue("30s") Duration leaseDuration,
        @DefaultValue("2s") Duration initialRetryDelay,
        @DefaultValue("5m") Duration maxRetryDelay) {

    OutboxProperties {
        if (batchSize < 1 || maxAttempts < 1 || confirmTimeout.toMillis() < 1 || initialRetryDelay.toMillis() < 1
                || leaseDuration.compareTo(confirmTimeout) <= 0 || maxRetryDelay.compareTo(initialRetryDelay) < 0) {
            throw new IllegalArgumentException("Cấu hình gửi lại của Outbox không hợp lệ.");
        }
    }

    long retryDelayMillis(int failures) {
        long delay = initialRetryDelay.toMillis();
        long maximum = maxRetryDelay.toMillis();
        for (int attempt = 1; attempt < failures && delay < maximum; attempt++) {
            delay += Math.min(delay, maximum - delay);
        }
        return delay;
    }
}
