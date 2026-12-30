package com.example.webhookengine.event;

public record CreateEventResult(
        CreateEventResponse response,
        boolean duplicate
) {
}
