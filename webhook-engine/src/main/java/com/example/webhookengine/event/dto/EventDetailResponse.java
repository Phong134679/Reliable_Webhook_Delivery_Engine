package com.example.webhookengine.event.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record EventDetailResponse(
        @JsonProperty("event_id") String eventId,
        @JsonProperty("idempotency_key") String idempotencyKey,
        @JsonProperty("event_type") String eventType,
        @JsonProperty("target_url") String targetUrl,
        @JsonProperty("status") String status,
        @JsonProperty("attempt_count") int attemptCount,
        @JsonProperty("max_attempts") int maxAttempts,
        @JsonProperty("next_retry_at") String nextRetryAt,
        @JsonProperty("last_error") String lastError,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("updated_at") String updatedAt,
        @JsonProperty("attempts") List<DeliveryAttemptResponse> attempts
) {
}
