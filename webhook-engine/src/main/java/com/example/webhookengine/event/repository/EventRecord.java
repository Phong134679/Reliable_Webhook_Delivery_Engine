package com.example.webhookengine.event.repository;

public record EventRecord(
        String id,
        String idempotencyKey,
        String eventType,
        String occurredAt,
        String targetUrl,
        String payloadJson,
        String status,
        int attemptCount,
        int maxAttempts,
        String nextRetryAt,
        String lockedUntil,
        String lastError,
        String createdAt,
        String updatedAt
) {
}
