package com.restaurant.catalog.realtime;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "realtime.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class TablesPublisher {
    public static final String ROUTING_KEY = "smartorder.tables.changed";

    public record TablesChanged() {}

    private final RabbitTemplate rabbitTemplate;
    // Mỗi tín hiệu yêu cầu đọc lại danh sách, nên một tín hiệu đang chờ đủ cho các thay đổi liên tiếp.
    private final ThreadPoolExecutor publisher = new ThreadPoolExecutor(
            1, 1, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(1),
            new ThreadPoolExecutor.DiscardPolicy());

    @TransactionalEventListener
    public void afterCommit(TablesChanged event) {
        publisher.execute(() -> {
            try {
                rabbitTemplate.convertAndSend("amq.topic", ROUTING_KEY, "changed");
            } catch (AmqpException ex) {
                log.warn("Không thể gửi tín hiệu cập nhật sơ đồ bàn qua RabbitMQ: {}", ex.getMessage());
            }
        });
    }

    @PreDestroy
    void shutdown() {
        publisher.shutdownNow();
    }
}
