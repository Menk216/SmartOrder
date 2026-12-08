package com.restaurant.realtime.outbox;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

final class OutboxStore {
    record Event(String id, String routingKey, String payload, int failures, long availableAt) {}

    private final JdbcTemplate jdbc;

    OutboxStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void insert(String routingKey, String payload, long now) {
        jdbc.update("""
                INSERT INTO realtime_outbox (id, routing_key, payload, status, created_at, available_at, failures)
                VALUES (?, ?, ?, 'PENDING', ?, ?, 0)
                """, UUID.randomUUID().toString(), routingKey, payload, now, now);
    }

    List<Event> findReady(long now, int limit) {
        return jdbc.query("""
                SELECT id, routing_key, payload, failures, available_at FROM realtime_outbox
                WHERE status = 'PENDING' AND available_at <= ?
                ORDER BY available_at, id LIMIT ?
                """, (rs, row) -> new Event(rs.getString("id"), rs.getString("routing_key"),
                rs.getString("payload"), rs.getInt("failures"), rs.getLong("available_at")), now, limit);
    }

    boolean claim(Event event, String token, long leaseUntil) {
        // Bản ghi đang chờ và bản ghi đã hết hạn giữ chỗ dùng chung chỉ mục truy vấn.
        return jdbc.update("""
                UPDATE realtime_outbox SET claim_token = ?, available_at = ?
                WHERE id = ? AND status = 'PENDING' AND available_at = ? AND failures = ?
                """, token, leaseUntil, event.id(), event.availableAt(), event.failures()) == 1;
    }

    boolean acknowledge(String id, String token) {
        return jdbc.update("""
                DELETE FROM realtime_outbox WHERE id = ? AND status = 'PENDING' AND claim_token = ?
                """, id, token) == 1;
    }

    boolean recordFailure(Event event, String token, long availableAt, String error, boolean dead) {
        return jdbc.update("""
                UPDATE realtime_outbox
                SET status = ?, available_at = ?, failures = failures + 1,
                    claim_token = NULL, failed_at = ?, last_error = ?
                WHERE id = ? AND status = 'PENDING' AND claim_token = ?
                """, dead ? "DEAD" : "PENDING", availableAt, dead ? availableAt : null,
                error, event.id(), token) == 1;
    }
}
