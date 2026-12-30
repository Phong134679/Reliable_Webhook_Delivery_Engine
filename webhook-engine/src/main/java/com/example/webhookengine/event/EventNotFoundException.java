package com.example.webhookengine.event;

public class EventNotFoundException extends RuntimeException {

    public EventNotFoundException(String eventId) {
        super("Không tìm thấy sự kiện với event_id: " + eventId);
    }
}
