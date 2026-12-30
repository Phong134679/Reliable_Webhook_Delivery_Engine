package com.example.webhookengine.event;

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
