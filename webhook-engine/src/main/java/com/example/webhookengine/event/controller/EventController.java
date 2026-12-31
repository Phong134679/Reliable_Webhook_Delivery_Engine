package com.example.webhookengine.event.controller;

import com.example.webhookengine.event.dto.CreateEventRequest;
import com.example.webhookengine.event.dto.CreateEventResponse;
import com.example.webhookengine.event.dto.EventDetailResponse;
import com.example.webhookengine.event.service.CreateEventResult;
import com.example.webhookengine.event.service.EventService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<CreateEventResponse> createEvent(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateEventRequest request
    ) {
        CreateEventResult result = eventService.createEvent(idempotencyKey, request);
        HttpStatus status = result.duplicate() ? HttpStatus.OK : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(result.response());
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventDetailResponse> getEvent(@PathVariable String eventId) {
        return ResponseEntity.ok(eventService.getEventDetail(eventId));
    }
}
