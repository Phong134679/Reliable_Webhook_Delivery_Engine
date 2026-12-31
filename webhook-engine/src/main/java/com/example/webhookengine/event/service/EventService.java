package com.example.webhookengine.event.service;

import com.example.webhookengine.event.dto.CreateEventRequest;
import com.example.webhookengine.event.dto.CreateEventResponse;
import com.example.webhookengine.event.dto.DeliveryAttemptResponse;
import com.example.webhookengine.event.dto.EventDetailResponse;
import com.example.webhookengine.event.exception.EventNotFoundException;
import com.example.webhookengine.event.exception.IdempotencyConflictException;
import com.example.webhookengine.event.exception.ValidationException;
import com.example.webhookengine.event.repository.DeliveryAttemptRecord;
import com.example.webhookengine.event.repository.EventRecord;
import com.example.webhookengine.event.repository.EventRepository;
import com.example.webhookengine.common.ErrorResponse.FieldErrorDetail;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class EventService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 128;
    private static final int MAX_EVENT_TYPE_LENGTH = 100;
    private static final int MAX_PAYLOAD_BYTES = 256 * 1024;
    private static final int DEFAULT_MAX_ATTEMPTS = 3;
    private static final String STATUS_PENDING = "PENDING";

    private final EventRepository eventRepository;
    private final ObjectMapper objectMapper;

    public EventService(EventRepository eventRepository, ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CreateEventResult createEvent(String idempotencyKey, CreateEventRequest request) {
        String normalizedKey = idempotencyKey == null ? "" : idempotencyKey.trim();
        String payloadJson = validateAndSerializePayload(normalizedKey, request);

        Optional<EventRecord> existing = eventRepository.findByIdempotencyKey(normalizedKey);
        if (existing.isPresent()) {
            return handleExisting(existing.get(), request, request.payload());
        }

        String now = Instant.now().toString();
        String eventId = generateEventId();
        EventRecord newRecord = new EventRecord(
                eventId,
                normalizedKey,
                request.eventType().trim(),
                request.occurredAt().trim(),
                request.targetUrl().trim(),
                payloadJson,
                STATUS_PENDING,
                0,
                DEFAULT_MAX_ATTEMPTS,
                null,
                null,
                null,
                now,
                now
        );

        try {
            eventRepository.insert(newRecord);
        } catch (DuplicateKeyException ex) {
            EventRecord concurrent = eventRepository.findByIdempotencyKey(normalizedKey)
                    .orElseThrow(() -> ex);
            return handleExisting(concurrent, request, request.payload());
        }

        CreateEventResponse response = new CreateEventResponse(
                newRecord.id(),
                newRecord.idempotencyKey(),
                newRecord.status(),
                false,
                newRecord.createdAt()
        );
        return new CreateEventResult(response, false);
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getEventDetail(String eventId) {
        EventRecord event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        List<DeliveryAttemptResponse> attempts = eventRepository.findAttemptsByEventId(eventId).stream()
                .map(EventService::toAttemptResponse)
                .toList();

        return new EventDetailResponse(
                event.id(),
                event.idempotencyKey(),
                event.eventType(),
                event.targetUrl(),
                event.status(),
                event.attemptCount(),
                event.maxAttempts(),
                event.nextRetryAt(),
                event.lastError(),
                event.createdAt(),
                event.updatedAt(),
                attempts
        );
    }

    private CreateEventResult handleExisting(EventRecord existing, CreateEventRequest request, JsonNode incomingPayload) {
        boolean sameEventType = existing.eventType().equals(request.eventType().trim());
        boolean sameTargetUrl = existing.targetUrl().equals(request.targetUrl().trim());
        JsonNode existingPayload = objectMapper.readTree(existing.payloadJson());
        boolean samePayload = existingPayload.equals(incomingPayload);

        if (!sameEventType || !sameTargetUrl || !samePayload) {
            throw new IdempotencyConflictException();
        }

        CreateEventResponse response = new CreateEventResponse(
                existing.id(),
                existing.idempotencyKey(),
                existing.status(),
                true,
                existing.createdAt()
        );
        return new CreateEventResult(response, true);
    }

    private String validateAndSerializePayload(String idempotencyKey, CreateEventRequest request) {
        List<FieldErrorDetail> details = new ArrayList<>();

        if (idempotencyKey.isEmpty() || idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            details.add(new FieldErrorDetail(
                    "Idempotency-Key",
                    "Header Idempotency-Key là bắt buộc và có độ dài từ 1 đến 128 ký tự."
            ));
        }

        if (request == null) {
            details.add(new FieldErrorDetail("body", "Request body là bắt buộc."));
            throw new ValidationException(details);
        }

        String eventType = request.eventType() == null ? "" : request.eventType().trim();
        if (eventType.isEmpty() || eventType.length() > MAX_EVENT_TYPE_LENGTH) {
            details.add(new FieldErrorDetail(
                    "event_type",
                    "event_type không được rỗng và tối đa 100 ký tự."
            ));
        }

        String occurredAt = request.occurredAt() == null ? "" : request.occurredAt().trim();
        if (occurredAt.isEmpty() || !isValidIso8601WithOffset(occurredAt)) {
            details.add(new FieldErrorDetail(
                    "occurred_at",
                    "occurred_at phải là chuỗi thời gian ISO-8601 hợp lệ có múi giờ."
            ));
        }

        String targetUrl = request.targetUrl() == null ? "" : request.targetUrl().trim();
        if (targetUrl.isEmpty() || !isValidHttpUrl(targetUrl)) {
            details.add(new FieldErrorDetail(
                    "target_url",
                    "URL phải sử dụng scheme http hoặc https hợp lệ."
            ));
        }

        String payloadJson = null;
        JsonNode payload = request.payload();
        if (payload == null || payload.isNull() || !payload.isObject()) {
            details.add(new FieldErrorDetail(
                    "payload",
                    "payload phải là một JSON object hợp lệ."
            ));
        } else {
            payloadJson = objectMapper.writeValueAsString(payload);
            int byteSize = payloadJson.getBytes(StandardCharsets.UTF_8).length;
            if (byteSize > MAX_PAYLOAD_BYTES) {
                details.add(new FieldErrorDetail(
                        "payload",
                        "payload vượt quá kích thước tối đa 256 KB."
                ));
            }
        }

        if (!details.isEmpty()) {
            throw new ValidationException(details);
        }

        return payloadJson;
    }

    private static boolean isValidIso8601WithOffset(String value) {
        try {
            OffsetDateTime.parse(value);
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    private static boolean isValidHttpUrl(String value) {
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            return scheme != null
                    && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    && host != null
                    && !host.isBlank();
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    private static String generateEventId() {
        return "evt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private static DeliveryAttemptResponse toAttemptResponse(DeliveryAttemptRecord record) {
        return new DeliveryAttemptResponse(
                record.attemptNo(),
                record.startedAt(),
                record.durationMs(),
                record.httpStatus(),
                record.errorType(),
                record.errorMessage()
        );
    }
}
