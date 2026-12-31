package com.example.webhookengine.event.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DeliveryAttemptResponse(
        @JsonProperty("attempt_no") int attemptNo,
        @JsonProperty("started_at") String startedAt,
        @JsonProperty("duration_ms") Long durationMs,
        @JsonProperty("http_status") Integer httpStatus,
        @JsonProperty("error_type") String errorType,
        @JsonProperty("error_message") String errorMessage
) {
}
