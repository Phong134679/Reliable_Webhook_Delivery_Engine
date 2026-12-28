package com.example.webhookengine.mock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Profile("dev")
@RequestMapping("/mock/consumer")
public class MockConsumerController {

    private static final Logger log = LoggerFactory.getLogger(MockConsumerController.class);

    @PostMapping("/ok")
    public ResponseEntity<Map<String, String>> ok(
            @RequestHeader(value = "X-Event-Id", required = false) String eventId,
            @RequestHeader(value = "X-Event-Type", required = false) String eventType,
            @RequestHeader(value = "X-Attempt-Number", required = false) String attemptNumber,
            @RequestBody(required = false) String body
    ) {
        log.info("Mock consumer received webhook: X-Event-Id={}, X-Event-Type={}, X-Attempt-Number={}, body={}",
                eventId, eventType, attemptNumber, body);
        return ResponseEntity.ok(Map.of("status", "received"));
    }

    @PostMapping("/fail-503")
    public ResponseEntity<Map<String, String>> fail503() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "simulated_service_unavailable"));
    }

    @PostMapping("/bad-400")
    public ResponseEntity<Map<String, String>> bad400() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "simulated_bad_request"));
    }
}
