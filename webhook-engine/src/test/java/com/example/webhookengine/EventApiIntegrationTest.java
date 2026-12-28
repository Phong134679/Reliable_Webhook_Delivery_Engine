package com.example.webhookengine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EventApiIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        Path dbFile = tempDir.resolve("webhook-engine-test.db");
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dbFile.toAbsolutePath());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sqlitePragmasAndSeedEventAreApplied() throws Exception {
        String journalMode = jdbcClient.sql("PRAGMA journal_mode;").query(String.class).single();
        Integer busyTimeout = jdbcClient.sql("PRAGMA busy_timeout;").query(Integer.class).single();
        Integer foreignKeys = jdbcClient.sql("PRAGMA foreign_keys;").query(Integer.class).single();

        assertThat(journalMode).isEqualToIgnoringCase("wal");
        assertThat(busyTimeout).isEqualTo(5000);
        assertThat(foreignKeys).isEqualTo(1);

        mockMvc.perform(get("/v1/events/evt_seed_0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.event_id").value("evt_seed_0001"))
                .andExpect(jsonPath("$.target_url").value("http://localhost:8080/mock/consumer/ok"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempts").isArray())
                .andExpect(jsonPath("$.attempts.length()").value(0));
    }

    @Test
    void createValidEventReturns202AndGetReturnsStoredEvent() throws Exception {
        String requestBody = """
                {
                  "event_type": "resource.updated",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "https://consumer.example.com/webhooks/events",
                  "payload": {
                    "resource_id": "res_1024",
                    "status": "completed",
                    "amount": 450000
                  }
                }
                """;

        MvcResult postResult = mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-create-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.event_id").isNotEmpty())
                .andExpect(jsonPath("$.idempotency_key").value("test-create-0001"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.duplicate").value(false))
                .andExpect(jsonPath("$.received_at").isNotEmpty())
                .andReturn();

        JsonNode created = objectMapper.readTree(postResult.getResponse().getContentAsString());
        String eventId = created.get("event_id").asString();

        mockMvc.perform(get("/v1/events/{eventId}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.event_id").value(eventId))
                .andExpect(jsonPath("$.idempotency_key").value("test-create-0001"))
                .andExpect(jsonPath("$.event_type").value("resource.updated"))
                .andExpect(jsonPath("$.target_url").value("https://consumer.example.com/webhooks/events"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempt_count").value(0))
                .andExpect(jsonPath("$.max_attempts").value(3))
                .andExpect(jsonPath("$.attempts").isArray())
                .andExpect(jsonPath("$.attempts.length()").value(0));
    }

    @Test
    void duplicateIdempotencyKeyWithSamePayloadReturns200AndSingleRow() throws Exception {
        String firstBody = """
                {
                  "event_type": "order.paid",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "http://localhost:8080/mock/consumer/ok",
                  "payload": {
                    "order_id": "ord_100",
                    "total": 120000
                  }
                }
                """;
        String secondBody = """
                {
                  "event_type": "order.paid",
                  "occurred_at": "2026-12-28T12:05:00Z",
                  "target_url": "http://localhost:8080/mock/consumer/ok",
                  "payload": {
                    "total": 120000,
                    "order_id": "ord_100"
                  }
                }
                """;

        MvcResult firstResult = mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-dup-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstBody))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.duplicate").value(false))
                .andReturn();

        String firstEventId = objectMapper.readTree(firstResult.getResponse().getContentAsString())
                .get("event_id")
                .asString();

        mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-dup-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.event_id").value(firstEventId))
                .andExpect(jsonPath("$.idempotency_key").value("test-dup-0001"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.duplicate").value(true));

        Integer rowCount = jdbcClient.sql("SELECT COUNT(*) FROM events WHERE idempotency_key = :key")
                .param("key", "test-dup-0001")
                .query(Integer.class)
                .single();
        assertThat(rowCount).isEqualTo(1);
    }

    @Test
    void duplicateIdempotencyKeyWithDifferentPayloadReturns409() throws Exception {
        String firstBody = """
                {
                  "event_type": "order.paid",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "http://localhost:8080/mock/consumer/ok",
                  "payload": {
                    "order_id": "ord_200",
                    "total": 100000
                  }
                }
                """;
        String conflictingBody = """
                {
                  "event_type": "order.paid",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "http://localhost:8080/mock/consumer/ok",
                  "payload": {
                    "order_id": "ord_200",
                    "total": 999999
                  }
                }
                """;

        mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-conflict-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstBody))
                .andExpect(status().isAccepted());

        mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-conflict-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictingBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error_code").value("IDEMPOTENCY_KEY_CONFLICT"));
    }

    @Test
    void missingIdempotencyKeyOrInvalidTargetUrlReturns400ValidationError() throws Exception {
        String validBody = """
                {
                  "event_type": "resource.created",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "https://consumer.example.com/hook",
                  "payload": { "id": 1 }
                }
                """;

        mockMvc.perform(post("/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details[0].field").value("Idempotency-Key"));

        String badSchemeBody = """
                {
                  "event_type": "resource.created",
                  "occurred_at": "2026-12-28T12:00:00Z",
                  "target_url": "ftp://consumer.example.com/hook",
                  "payload": { "id": 1 }
                }
                """;

        mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-invalid-url-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badSchemeBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details[0].field").value("target_url"));
    }

    @Test
    void getNonExistentEventReturns404() throws Exception {
        mockMvc.perform(get("/v1/events/evt_does_not_exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidPayloadAndOccurredAtReturn400ValidationError() throws Exception {
        String badBody = """
                {
                  "event_type": "",
                  "occurred_at": "2026-12-28T12:00:00",
                  "target_url": "https://consumer.example.com/hook",
                  "payload": ["not", "an", "object"]
                }
                """;

        mockMvc.perform(post("/v1/events")
                        .header("Idempotency-Key", "test-invalid-fields-0001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.length()").value(3));
    }

    @Test
    void mockConsumerEndpointsRespondInDevProfile() throws Exception {
        mockMvc.perform(post("/mock/consumer/ok")
                        .header("X-Event-Id", "evt_mock_1")
                        .header("X-Event-Type", "resource.updated")
                        .header("X-Attempt-Number", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ok\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/mock/consumer/fail-503"))
                .andExpect(status().isServiceUnavailable());

        mockMvc.perform(post("/mock/consumer/bad-400"))
                .andExpect(status().isBadRequest());
    }
}
