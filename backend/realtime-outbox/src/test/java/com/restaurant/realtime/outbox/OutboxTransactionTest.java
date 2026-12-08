package com.restaurant.realtime.outbox;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = OutboxTransactionTest.TestApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:outbox_jpa;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:realtime-outbox-schema.sql",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "realtime.enabled=true",
        "realtime.outbox.poll-interval=1h"
})
class OutboxTransactionTest {
    private static final String TOPIC = "smartorder.orders.changed";

    @Autowired
    private OutboxWriter writer;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void commitsBusinessChangeAndNotificationTogether() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            entityManager.persist(new BusinessChange(1L));
            writer.enqueueChange(TOPIC);
        });

        assertThat(jdbc.queryForList("SELECT id FROM outbox_test_business", Long.class)).containsExactly(1L);
        assertThat(jdbc.queryForList("SELECT routing_key FROM realtime_outbox", String.class)).containsExactly(TOPIC);
    }

    @Test
    void rollsBackBusinessChangeAndNotificationTogether() {
        long businessId = 2L;
        String routingKey = TOPIC + ".rollback";
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            entityManager.persist(new BusinessChange(businessId));
            entityManager.flush();
            writer.enqueueChange(routingKey);
            status.setRollbackOnly();
        });

        assertThat(jdbc.queryForList("SELECT id FROM outbox_test_business WHERE id = ?", Long.class, businessId))
                .isEmpty();
        assertThat(jdbc.queryForList("SELECT id FROM realtime_outbox WHERE routing_key = ?", String.class, routingKey))
                .isEmpty();
    }

    @Test
    void requiresAnExistingTransaction() {
        assertThatThrownBy(() -> writer.enqueueChange(TOPIC)).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = OutboxTransactionTest.class)
    @Import(OutboxConfiguration.class)
    static class TestApplication {}

    @Entity
    @Table(name = "outbox_test_business")
    static class BusinessChange {
        @Id
        private Long id;

        protected BusinessChange() {}

        BusinessChange(Long id) {
            this.id = id;
        }
    }
}
