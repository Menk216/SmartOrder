package com.restaurant.booking.realtime;

import com.restaurant.booking.security.JwtTokenParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ExecutorSubscribableChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RealtimeStompAccessTest {
    private final String secret = UUID.randomUUID().toString();
    private final RealtimeStompAccess access = new RealtimeStompAccess(new JwtTokenParser(secret));
    private final ExecutorSubscribableChannel channel = new ExecutorSubscribableChannel();

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    void staffCanSubscribeWithValidToken(String role) {
        StompHeaderAccessor connect = connect(role, Instant.now().plusSeconds(60));
        apply(connect);
        assertNull(connect.getFirstNativeHeader("Authorization"));
        assertNull(connect.getFirstNativeHeader("login"));
        StompHeaderAccessor subscribe = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscribe.setUser(connect.getUser());
        subscribe.setDestination(RealtimeStompAccess.ORDERS_TOPIC);
        subscribe.setSubscriptionId("orders");
        assertDoesNotThrow(() -> apply(subscribe));
    }

    @Test
    void guestsCanSubscribeOnlyToTablesAndCannotSetBrokerQueueOptions() {
        StompHeaderAccessor subscribe = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscribe.setDestination(RealtimeStompAccess.TABLES_TOPIC);
        subscribe.addNativeHeader("destination", RealtimeStompAccess.ORDERS_TOPIC);
        subscribe.setSubscriptionId("tables");
        subscribe.setReceipt("ready");
        subscribe.setNativeHeader("durable", "true");
        subscribe.setNativeHeader("x-queue-name", "another-queue");

        apply(subscribe);

        assertEquals(List.of(RealtimeStompAccess.TABLES_TOPIC), subscribe.getNativeHeader("destination"));
        assertEquals("ready", subscribe.getReceipt());
        assertNull(subscribe.getNativeHeader("durable"));
        assertNull(subscribe.getNativeHeader("x-queue-name"));
        for (String destination : List.of(RealtimeStompAccess.ORDERS_TOPIC, "/topic/#", "/queue/orders")) {
            StompHeaderAccessor other = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
            other.setDestination(destination);
            other.setSubscriptionId("orders");
            assertThrows(AccessDeniedException.class, () -> apply(other));
        }
        subscribe.setSubscriptionId("another-id");
        assertThrows(AccessDeniedException.class, () -> apply(subscribe));
    }

    @Test
    void customerAndExpiredStaffCannotSubscribeToOrders() {
        StompHeaderAccessor customer = connect("CUSTOMER", Instant.now().plusSeconds(60));
        apply(customer);
        StompHeaderAccessor subscribe = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscribe.setDestination(RealtimeStompAccess.ORDERS_TOPIC);
        subscribe.setSubscriptionId("orders");
        subscribe.setUser(customer.getUser());
        assertThrows(AccessDeniedException.class, () -> apply(subscribe));

        Instant expired = Instant.now().minusSeconds(60);
        StompHeaderAccessor expiredConnect = connect("STAFF", expired);
        assertThrows(AccessDeniedException.class, () -> apply(expiredConnect));
        assertFalse(RealtimeStompAccess.isStaff(new RealtimeStompAccess.RealtimePrincipal("staff", "STAFF", expired)));
    }

    @Test
    void clientsCannotPublish() {
        StompHeaderAccessor send = StompHeaderAccessor.create(StompCommand.SEND);
        send.setDestination(RealtimeStompAccess.TABLES_TOPIC);
        assertThrows(AccessDeniedException.class, () -> apply(send));
    }

    private StompHeaderAccessor connect(String role, Instant expiration) {
        String token = Jwts.builder()
                .subject("test-user")
                .claim("role", role)
                .expiration(Date.from(expiration))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
        StompHeaderAccessor connect = StompHeaderAccessor.create(StompCommand.CONNECT);
        connect.setNativeHeader("Authorization", "Bearer " + token);
        connect.setLogin("client-login");
        return connect;
    }

    private void apply(StompHeaderAccessor headers) {
        headers.setLeaveMutable(true);
        access.preSend(MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders()), channel);
    }
}
