package com.example.webhookengine.event.service;

import com.example.webhookengine.event.dto.CreateEventResponse;

public record CreateEventResult(
        CreateEventResponse response,
        boolean duplicate
) {
}
