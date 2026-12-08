package com.restaurant.realtime.outbox;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

public class OutboxWriter {
    private static final String CHANGE_SIGNAL = "changed";

    private final OutboxStore store;
    private final Clock clock;

    OutboxWriter(OutboxStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /** Ghi tín hiệu vào cùng giao dịch đang lưu thay đổi nghiệp vụ. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueueChange(String routingKey) {
        store.insert(routingKey, CHANGE_SIGNAL, clock.millis());
    }
}
