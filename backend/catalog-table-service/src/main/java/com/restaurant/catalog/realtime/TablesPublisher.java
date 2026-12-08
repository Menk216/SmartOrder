package com.restaurant.catalog.realtime;

import com.restaurant.realtime.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "realtime.enabled", havingValue = "true")
@RequiredArgsConstructor
public class TablesPublisher {
    public static final String ROUTING_KEY = "smartorder.tables.changed";

    public record TablesChanged() {}

    private final OutboxWriter outbox;

    @EventListener
    public void recordChange(TablesChanged event) {
        outbox.enqueueChange(ROUTING_KEY);
    }
}
