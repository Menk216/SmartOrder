package com.restaurant.realtime.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.util.UUID;

final class OutboxRelay {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxStore store;
    private final RabbitOutboxSender sender;
    private final OutboxProperties properties;
    private final Clock clock;

    OutboxRelay(OutboxStore store, RabbitOutboxSender sender, OutboxProperties properties, Clock clock) {
        this.store = store;
        this.sender = sender;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "${realtime.outbox.poll-interval:1s}",
            fixedDelayString = "${realtime.outbox.poll-interval:1s}", scheduler = "realtimeOutboxScheduler")
    void dispatch() {
        try {
            for (var event : store.findReady(clock.millis(), properties.batchSize())) {
                dispatch(event);
            }
        } catch (InterruptedException ex) {
            // Tiến trình khác có thể nhận lại bản ghi khi thời hạn giữ chỗ kết thúc.
            Thread.currentThread().interrupt();
        }
    }

    private void dispatch(OutboxStore.Event event) throws InterruptedException {
        String token = UUID.randomUUID().toString();
        long leaseUntil = clock.millis() + properties.leaseDuration().toMillis();
        if (!store.claim(event, token, leaseUntil)) {
            return;
        }

        var result = sender.send(event, token);
        if (result == RabbitOutboxSender.Result.CONFIRMED) {
            store.acknowledge(event.id(), token);
            return;
        }

        int failures = event.failures() + 1;
        boolean dead = failures >= properties.maxAttempts();
        long nextAttempt = clock.millis() + (dead ? 0 : properties.retryDelayMillis(failures));
        if (store.recordFailure(event, token, nextAttempt, result.name(), dead)) {
            if (dead) {
                log.error("Đã chuyển sự kiện vào hàng đợi lỗi, id={}, topic={}, số lần lỗi={}, nguyên nhân={}",
                        event.id(), event.routingKey(), failures, result);
            } else if (failures == 1) {
                log.warn("Sẽ gửi lại sự kiện thời gian thực, id={}, topic={}, nguyên nhân={}",
                        event.id(), event.routingKey(), result);
            }
        }
    }
}
