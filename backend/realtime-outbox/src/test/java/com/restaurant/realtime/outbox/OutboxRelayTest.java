package com.restaurant.realtime.outbox;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

class OutboxRelayTest {
    private static final String ROUTING_KEY = "smartorder.orders.changed";
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochMilli(10_000), ZoneOffset.UTC);
    private static final OutboxProperties PROPERTIES = new OutboxProperties(20, 2, Duration.ofSeconds(5),
            Duration.ofSeconds(30), Duration.ofSeconds(2), Duration.ofMinutes(5));

    private EmbeddedDatabase database;
    private JdbcTemplate jdbc;
    private OutboxStore store;

    @BeforeEach
    void setUp() {
        database = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2)
                .setName("relay-" + UUID.randomUUID() + ";MODE=MySQL").build();
        new ResourceDatabasePopulator(new ClassPathResource("realtime-outbox-schema.sql")).execute(database);
        jdbc = new JdbcTemplate(database);
        store = new OutboxStore(jdbc);
    }

    @AfterEach
    void tearDown() {
        if (database != null) {
            database.shutdown();
        }
    }

    @Test
    void unavailableBrokerRetriesThenMovesEventToDeadLetterQueue() throws IOException {
        var factory = factory(unusedPort());
        try {
            store.insert(ROUTING_KEY, "changed", CLOCK.millis());
            var clockAfterBackoff = Clock.offset(CLOCK, PROPERTIES.initialRetryDelay());
            var sender = new RabbitOutboxSender(new RabbitTemplate(factory), PROPERTIES);

            new OutboxRelay(store, sender, PROPERTIES, CLOCK).dispatch();
            assertThat(store.findReady(clockAfterBackoff.millis() - 1, 10)).isEmpty();
            assertThat(store.findReady(clockAfterBackoff.millis(), 10)).hasSize(1);

            new OutboxRelay(store, sender, PROPERTIES, clockAfterBackoff).dispatch();
            assertThat(jdbc.queryForList("SELECT status, failures, last_error FROM realtime_outbox"))
                    .containsExactly(Map.of("STATUS", "DEAD", "FAILURES", 2, "LAST_ERROR", "CONNECTION_FAILED"));
        } finally {
            factory.destroy();
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "OUTBOX_TEST_RABBIT_PORT", matches = "[0-9]+")
    void retryAfterBrokerRecoversPublishesTheSameEventIdAndRemovesItAfterConfirm() throws IOException {
        var unavailable = factory(unusedPort());
        var available = factory(Integer.parseInt(System.getenv("OUTBOX_TEST_RABBIT_PORT")));
        available.setUsername(System.getenv("OUTBOX_TEST_RABBIT_USER"));
        available.setPassword(System.getenv("OUTBOX_TEST_RABBIT_PASSWORD"));
        try {
            String routingKey = "smartorder.outbox.test." + UUID.randomUUID();
            store.insert(routingKey, "changed", CLOCK.millis());
            String id = store.findReady(CLOCK.millis(), 10).get(0).id();
            var firstAttempt = new RabbitOutboxSender(new RabbitTemplate(unavailable), PROPERTIES);
            new OutboxRelay(store, firstAttempt, PROPERTIES, CLOCK).dispatch();

            var rabbit = new RabbitTemplate(available);
            String queue = new RabbitAdmin(rabbit).declareQueue().getName();
            new RabbitAdmin(rabbit).declareBinding(new Binding(queue, Binding.DestinationType.QUEUE,
                    "amq.topic", routingKey, Map.of()));

            var retryClock = Clock.offset(CLOCK, PROPERTIES.initialRetryDelay());
            new OutboxRelay(store, new RabbitOutboxSender(rabbit, PROPERTIES), PROPERTIES, retryClock).dispatch();

            var message = rabbit.receive(queue);
            assertThat(message).isNotNull();
            assertThat(message.getMessageProperties().getMessageId()).isEqualTo(id);
            assertThat(new String(message.getBody(), UTF_8)).isEqualTo("changed");
            assertThat(jdbc.queryForList("SELECT id FROM realtime_outbox")).isEmpty();
        } finally {
            available.destroy();
            unavailable.destroy();
        }
    }

    private static CachingConnectionFactory factory(int port) {
        var factory = new CachingConnectionFactory("127.0.0.1", port);
        factory.setConnectionTimeout(1_000);
        factory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        return factory;
    }

    private static int unusedPort() throws IOException {
        try (var socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
