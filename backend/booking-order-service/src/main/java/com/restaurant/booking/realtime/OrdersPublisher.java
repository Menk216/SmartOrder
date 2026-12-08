package com.restaurant.booking.realtime;

import com.restaurant.realtime.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "realtime.enabled", havingValue = "true")
@RequiredArgsConstructor
public class OrdersPublisher {
    public static final String ROUTING_KEY = "smartorder.orders.changed";

    public record OrdersChanged() {}

    private final OutboxWriter outbox;

    @EventListener
    public void recordChange(OrdersChanged event) {
        outbox.enqueueChange(ROUTING_KEY);
    }
}
