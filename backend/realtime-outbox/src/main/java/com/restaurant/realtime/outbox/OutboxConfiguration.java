package com.restaurant.realtime.outbox;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "realtime.enabled", havingValue = "true")
@EnableConfigurationProperties(OutboxProperties.class)
@EnableScheduling
public class OutboxConfiguration {
    @Bean
    OutboxStore outboxStore(JdbcTemplate jdbc) {
        return new OutboxStore(jdbc);
    }

    @Bean
    OutboxWriter outboxWriter(OutboxStore store) {
        return new OutboxWriter(store, Clock.systemUTC());
    }

    @Bean
    OutboxRelay outboxRelay(OutboxStore store, RabbitTemplate rabbit, OutboxProperties properties) {
        return new OutboxRelay(store, new RabbitOutboxSender(rabbit, properties), properties, Clock.systemUTC());
    }

    @Bean(defaultCandidate = false)
    ThreadPoolTaskScheduler realtimeOutboxScheduler() {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setThreadNamePrefix("realtime-outbox-");
        return scheduler;
    }
}
