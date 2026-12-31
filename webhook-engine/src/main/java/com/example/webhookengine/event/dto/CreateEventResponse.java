package com.example.webhookengine.event.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateEventResponse(
        @JsonProperty("event_id") String eventId,
        @JsonProperty("idempotency_key") String idempotencyKey,
        @JsonProperty("status") String status,
        @JsonProperty("duplicate") boolean duplicate,
        @JsonProperty("received_at") String receivedAt
) {
}
