package com.restaurant.realtime.outbox;

import org.springframework.amqp.AmqpAuthenticationException;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class RabbitOutboxSender {
    private static final String TOPIC_EXCHANGE = "amq.topic";

    enum Result { CONFIRMED, NACKED, AUTHENTICATION_FAILED, CONNECTION_FAILED, PUBLISH_FAILED, CONFIRM_FAILED, CONFIRM_TIMEOUT }

    private final RabbitTemplate rabbit;
    private final OutboxProperties properties;

    RabbitOutboxSender(RabbitTemplate rabbit, OutboxProperties properties) {
        this.rabbit = rabbit;
        this.properties = properties;
    }

    Result send(OutboxStore.Event event, String token) throws InterruptedException {
        var correlation = new CorrelationData(token);
        try {
            rabbit.convertAndSend(TOPIC_EXCHANGE, event.routingKey(), event.payload(), message -> {
                message.getMessageProperties().setMessageId(event.id());
                return message;
            }, correlation);
            var confirm = correlation.getFuture().get(properties.confirmTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return confirm.isAck() ? Result.CONFIRMED : Result.NACKED;
        } catch (AmqpAuthenticationException ex) {
            return Result.AUTHENTICATION_FAILED;
        } catch (AmqpConnectException ex) {
            return Result.CONNECTION_FAILED;
        } catch (AmqpException ex) {
            return Result.PUBLISH_FAILED;
        } catch (ExecutionException ex) {
            return Result.CONFIRM_FAILED;
        } catch (TimeoutException ex) {
            return Result.CONFIRM_TIMEOUT;
        }
    }
}
