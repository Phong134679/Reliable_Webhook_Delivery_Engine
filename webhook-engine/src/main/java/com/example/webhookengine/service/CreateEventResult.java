package com.example.webhookengine.service;

import com.example.webhookengine.api.CreateEventResponse;

public record CreateEventResult(
        CreateEventResponse response,
        boolean duplicate
) {
}
