package com.example.webhookengine.event.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class EventRepository {

    private final JdbcClient jdbcClient;

    public EventRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void insert(EventRecord event) {
        jdbcClient.sql("""
                        INSERT INTO events (
                            id, idempotency_key, event_type, occurred_at, target_url,
                            payload_json, status, attempt_count, max_attempts,
                            next_retry_at, locked_until, last_error, created_at, updated_at
                        ) VALUES (
                            :id, :idempotencyKey, :eventType, :occurredAt, :targetUrl,
                            :payloadJson, :status, :attemptCount, :maxAttempts,
                            :nextRetryAt, :lockedUntil, :lastError, :createdAt, :updatedAt
                        )
                        """)
                .param("id", event.id())
                .param("idempotencyKey", event.idempotencyKey())
                .param("eventType", event.eventType())
                .param("occurredAt", event.occurredAt())
                .param("targetUrl", event.targetUrl())
                .param("payloadJson", event.payloadJson())
                .param("status", event.status())
                .param("attemptCount", event.attemptCount())
                .param("maxAttempts", event.maxAttempts())
                .param("nextRetryAt", event.nextRetryAt())
                .param("lockedUntil", event.lockedUntil())
                .param("lastError", event.lastError())
                .param("createdAt", event.createdAt())
                .param("updatedAt", event.updatedAt())
                .update();
    }

    public Optional<EventRecord> findByIdempotencyKey(String idempotencyKey) {
        return jdbcClient.sql("""
                        SELECT id, idempotency_key, event_type, occurred_at, target_url,
                               payload_json, status, attempt_count, max_attempts,
                               next_retry_at, locked_until, last_error, created_at, updated_at
                        FROM events
                        WHERE idempotency_key = :idempotencyKey
                        """)
                .param("idempotencyKey", idempotencyKey)
                .query(EventRepository::mapEvent)
                .optional();
    }

    public Optional<EventRecord> findById(String eventId) {
        return jdbcClient.sql("""
                        SELECT id, idempotency_key, event_type, occurred_at, target_url,
                               payload_json, status, attempt_count, max_attempts,
                               next_retry_at, locked_until, last_error, created_at, updated_at
                        FROM events
                        WHERE id = :eventId
                        """)
                .param("eventId", eventId)
                .query(EventRepository::mapEvent)
                .optional();
    }

    public List<DeliveryAttemptRecord> findAttemptsByEventId(String eventId) {
        return jdbcClient.sql("""
                        SELECT id, event_id, attempt_no, started_at, duration_ms,
                               http_status, error_type, error_message
                        FROM delivery_attempts
                        WHERE event_id = :eventId
                        ORDER BY attempt_no ASC
                        """)
                .param("eventId", eventId)
                .query(EventRepository::mapAttempt)
                .list();
    }

    private static EventRecord mapEvent(ResultSet rs, int rowNum) throws SQLException {
        return new EventRecord(
                rs.getString("id"),
                rs.getString("idempotency_key"),
                rs.getString("event_type"),
                rs.getString("occurred_at"),
                rs.getString("target_url"),
                rs.getString("payload_json"),
                rs.getString("status"),
                rs.getInt("attempt_count"),
                rs.getInt("max_attempts"),
                rs.getString("next_retry_at"),
                rs.getString("locked_until"),
                rs.getString("last_error"),
                rs.getString("created_at"),
                rs.getString("updated_at")
        );
    }

    private static DeliveryAttemptRecord mapAttempt(ResultSet rs, int rowNum) throws SQLException {
        long duration = rs.getLong("duration_ms");
        Long durationMs = rs.wasNull() ? null : duration;
        int status = rs.getInt("http_status");
        Integer httpStatus = rs.wasNull() ? null : status;
        return new DeliveryAttemptRecord(
                rs.getLong("id"),
                rs.getString("event_id"),
                rs.getInt("attempt_no"),
                rs.getString("started_at"),
                durationMs,
                httpStatus,
                rs.getString("error_type"),
                rs.getString("error_message")
        );
    }
}
