package com.example.webhookengine.repository;

public record DeliveryAttemptRecord(
        long id,
        String eventId,
        int attemptNo,
        String startedAt,
        Long durationMs,
        Integer httpStatus,
        String errorType,
        String errorMessage
) {
}
