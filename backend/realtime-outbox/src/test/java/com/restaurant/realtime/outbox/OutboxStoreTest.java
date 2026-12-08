package com.restaurant.realtime.outbox;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxStoreTest {
    private static final long NOW = 1_000;
    private static final String TOPIC = "smartorder.tables.changed";

    private EmbeddedDatabase database;
    private JdbcTemplate jdbc;
    private OutboxStore store;

    @BeforeEach
    void setUp() {
        database = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2)
                .setName("outbox-" + UUID.randomUUID() + ";MODE=MySQL").build();
        var schema = new ResourceDatabasePopulator(new ClassPathResource("realtime-outbox-schema.sql"));
        schema.execute(database);
        schema.execute(database);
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
    void competingWorkersAndExpiredLeaseCannotAcknowledgeEachOthersWork() {
        var secondWorker = new OutboxStore(jdbc);
        store.insert(TOPIC, "changed", NOW);
        var event = store.findReady(NOW, 10).get(0);
        var competingSnapshot = secondWorker.findReady(NOW, 10).get(0);

        assertThat(store.claim(event, "first", NOW + 10)).isTrue();
        assertThat(secondWorker.claim(competingSnapshot, "second", NOW + 10)).isFalse();
        assertThat(secondWorker.findReady(NOW + 9, 10)).isEmpty();

        var recovered = secondWorker.findReady(NOW + 10, 10).get(0);
        assertThat(secondWorker.claim(recovered, "second", NOW + 20)).isTrue();
        assertThat(store.acknowledge(event.id(), "first")).isFalse();
        assertThat(store.recordFailure(event, "first", NOW + 50, "CONFIRM_TIMEOUT", true)).isFalse();
        assertThat(secondWorker.acknowledge(recovered.id(), "second")).isTrue();
        assertThat(jdbc.queryForList("SELECT id FROM realtime_outbox")).isEmpty();
    }

    @Test
    void retryWaitsForBackoffAndDeadLetterIsPreservedUntilReplayed() {
        store.insert(TOPIC, "changed", NOW);
        var event = store.findReady(NOW, 10).get(0);
        assertThat(store.claim(event, "first", NOW + 5)).isTrue();
        assertThat(store.recordFailure(event, "first", NOW + 10, "CONFIRM_TIMEOUT", false)).isTrue();
        assertThat(store.findReady(NOW + 9, 10)).isEmpty();

        var retry = store.findReady(NOW + 10, 10).get(0);
        assertThat(retry.failures()).isEqualTo(1);
        assertThat(store.claim(retry, "second", NOW + 15)).isTrue();
        assertThat(store.recordFailure(retry, "second", NOW + 20, "NACKED", true)).isTrue();
        assertThat(store.findReady(NOW + 100, 10)).isEmpty();
        assertThat(jdbc.queryForList("SELECT id, last_error, failures FROM realtime_outbox WHERE status = 'DEAD'"))
                .hasSize(1)
                .first()
                .satisfies(row -> assertThat(row)
                        .containsEntry("id", event.id())
                        .containsEntry("last_error", "NACKED")
                        .containsEntry("failures", 2));

        jdbc.update("""
                UPDATE realtime_outbox SET status = 'PENDING', failures = 0, available_at = 0,
                    claim_token = NULL, failed_at = NULL, last_error = NULL
                WHERE id = ? AND status = 'DEAD'
                """, event.id());
        assertThat(store.findReady(NOW, 10)).singleElement()
                .satisfies(replayed -> {
                    assertThat(replayed.id()).isEqualTo(event.id());
                    assertThat(replayed.failures()).isZero();
                });
    }
}
