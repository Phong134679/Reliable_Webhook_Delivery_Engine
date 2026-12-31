package com.example.webhookengine.event.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

public record CreateEventRequest(
        @JsonProperty("event_type") String eventType,
        @JsonProperty("occurred_at") String occurredAt,
        @JsonProperty("target_url") String targetUrl,
        @JsonProperty("payload") JsonNode payload
) {
}
