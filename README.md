# Reliable Webhook Delivery Engine

Dịch vụ trung gian độc lập tiếp nhận, kiểm tra hợp lệ, chống trùng lặp, lưu trữ bền vững và truy vết sự kiện webhook qua HTTP.

> **Trạng thái hiện tại:** `v1.0 — Step 1 (Walking Skeleton)`
> Đã hoàn thiện tầng tiếp nhận sự kiện, chống trùng lặp (`Idempotency-Key`), lưu trữ SQLite WAL + Flyway migration, API tra cứu sự kiện, mock consumer cho môi trường `dev` và bộ integration tests.

## Công nghệ sử dụng

- **Ngôn ngữ:** Java 21
- **Framework:** Spring Boot `4.2.1` (WebMVC, Validation, JDBC)
- **Database:** SQLite (`org.xerial:sqlite-jdbc:3.49.1.0`) chạy ở chế độ `WAL` (`busy_timeout=5000`, `foreign_keys=ON`, Hikari pool size `1`)
- **Migration:** Flyway (`flyway-core`)
- **Build tool:** Gradle Wrapper (`./gradlew`)
- **Testing:** JUnit 5, Spring Boot Test, MockMvc (dùng file SQLite tạm `@TempDir`, không đụng dữ liệu local)

> Dự án chủ động dùng `JdbcClient` / SQL thuần, **không dùng JPA/Hibernate**.

## Cấu trúc mã nguồn

Dự án được tổ chức theo cấu trúc **Feature-Based** bên trong `webhook-engine/`.

```text
webhook-engine/
├── src/main/java/com/example/webhookengine/
│   ├── WebhookEngineApplication.java   # Tự tạo thư mục data/ trước khi kết nối SQLite
│   ├── event/                          # Toàn bộ luồng tiếp nhận, validation, idempotency, lưu trữ & tra cứu sự kiện
│   │   ├── EventController.java
│   │   ├── CreateEventRequest.java
│   │   ├── CreateEventResponse.java
│   │   ├── EventDetailResponse.java
│   │   ├── DeliveryAttemptResponse.java
│   │   ├── EventService.java
│   │   ├── CreateEventResult.java
│   │   ├── EventNotFoundException.java
│   │   ├── IdempotencyConflictException.java
│   │   ├── ValidationException.java
│   │   ├── EventRepository.java
│   │   ├── EventRecord.java
│   │   └── DeliveryAttemptRecord.java
│   ├── common/                         # Hạ tầng xử lý lỗi HTTP dùng chung
│   │   ├── ApiExceptionHandler.java
│   │   └── ErrorResponse.java
│   └── mock/                           # MockConsumerController (chỉ bật với @Profile("dev"))
│       └── MockConsumerController.java
│
├── src/main/resources/
│   ├── application.yml                 # Cấu hình server, profile dev, SQLite WAL & Flyway
│   └── db/migration/
│       ├── V1__init.sql                # Bảng events, delivery_attempts & indexes
│       └── V2__seed_sample.sql         # Dữ liệu mẫu evt_seed_0001 (PENDING)
│
└── src/test/java/com/example/webhookengine/
    ├── EventApiIntegrationTest.java    # Integration tests đầy đủ cho Step 1
    └── WebhookEngineApplicationTests.java
```

### Trách nhiệm của từng feature

- **`event/`**: toàn bộ luồng tiếp nhận `POST /v1/events`, kiểm tra dữ liệu đầu vào, chống trùng lặp theo `Idempotency-Key`, lưu trữ SQLite qua `JdbcClient` và tra cứu `GET /v1/events/{event_id}`.
- **`common/`**: bộ chuyển đổi ngoại lệ tập trung (`ApiExceptionHandler`) sang HTTP error response (`400`, `404`, `409`) kèm cấu trúc `ErrorResponse`.
- **`mock/`**: endpoint consumer giả lập (`/mock/consumer/*`), chỉ bật khi `profile = dev`.

> **Lộ trình mở rộng Feature-Based:** Khi triển khai các bước tiếp theo (ví dụ Step 2), các tính năng mới sẽ được tách thành package độc lập như `delivery/`, `replay/`, ... mà không làm rối package `event/`.

## Yêu cầu môi trường

- **JDK 21** (`java -version` trả về 21.x)
- Không cần cài thêm database server hay Docker.

## Chạy ứng dụng & kiểm thử

> **Lưu ý:** Các lệnh `./gradlew` phải được chạy bên trong thư mục `webhook-engine/`.

### 1. Chạy kiểm thử tự động

```bash
cd webhook-engine
./gradlew clean test
```

### 2. Khởi chạy server cục bộ

```bash
./gradlew bootRun
```

- Mặc định chạy tại `http://localhost:8080` với profile `dev`.
- Database SQLite được tự động tạo tại `./data/webhook-engine.db` và Flyway tự chạy `V1__init.sql`, `V2__seed_sample.sql` (nạp sẵn `evt_seed_0001`).

## API đã triển khai (Step 1)

### `POST /v1/events`

Ghi nhận một sự kiện mới vào bảng `events` ở trạng thái `PENDING`.

- **Header bắt buộc:** `Idempotency-Key` (1–128 ký tự)
- **Body JSON:**
  - `event_type`: string, không rỗng, tối đa 100 ký tự
  - `occurred_at`: chuỗi ISO-8601 có múi giờ (ví dụ `2026-12-28T12:00:00Z`)
  - `target_url`: URL hợp lệ với scheme `http://` hoặc `https://`
  - `payload`: JSON object, tối đa `256 KB`
- **Phản hồi:**
  - `202 Accepted` — tiếp nhận mới thành công (`duplicate: false`)
  - `200 OK` — trùng `Idempotency-Key` và cùng nội dung (`event_type`, `target_url`, `payload`), trả `duplicate: true` và giữ nguyên `event_id` cũ
  - `409 Conflict` — trùng `Idempotency-Key` nhưng khác nội dung (`error_code: IDEMPOTENCY_KEY_CONFLICT`)
  - `400 Bad Request` — dữ liệu/header không hợp lệ (`error_code: VALIDATION_ERROR` kèm mảng `details`)

### `GET /v1/events/{event_id}`

Trả về trạng thái hiện tại của sự kiện cùng danh sách `attempts` (append-only, sắp xếp theo `attempt_no`). Trả về `404 Not Found` nếu không tìm thấy.

### Mock Webhook Consumer (`@Profile("dev")`)

- `POST /mock/consumer/ok` — log headers (`X-Event-Id`, `X-Event-Type`, `X-Attempt-Number`) + body và trả `200 OK`
- `POST /mock/consumer/fail-503` — trả `503 Service Unavailable`
- `POST /mock/consumer/bad-400` — trả `400 Bad Request`

## Ví dụ kiểm tra nhanh với `curl`

**Tạo sự kiện mới (`202 Accepted`):**
```bash
curl -i -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-key-0001" \
  -d '{
    "event_type": "resource.updated",
    "occurred_at": "2026-12-28T12:00:00Z",
    "target_url": "http://localhost:8080/mock/consumer/ok",
    "payload": { "resource_id": "res_1024", "status": "completed" }
  }'
```

**Gửi trùng `Idempotency-Key` cùng nội dung (`200 OK`, `duplicate: true`):**
```bash
curl -i -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-key-0001" \
  -d '{
    "event_type": "resource.updated",
    "occurred_at": "2026-12-28T12:00:00Z",
    "target_url": "http://localhost:8080/mock/consumer/ok",
    "payload": { "status": "completed", "resource_id": "res_1024" }
  }'
```

**Gửi trùng `Idempotency-Key` khác nội dung (`409 Conflict`):**
```bash
curl -i -X POST http://localhost:8080/v1/events \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-key-0001" \
  -d '{
    "event_type": "resource.updated",
    "occurred_at": "2026-12-28T12:00:00Z",
    "target_url": "http://localhost:8080/mock/consumer/ok",
    "payload": { "resource_id": "res_9999", "status": "failed" }
  }'
```

**Tra cứu sự kiện mẫu đã seed (`200 OK`):**
```bash
curl -i http://localhost:8080/v1/events/evt_seed_0001
```

## Phạm vi chưa triển khai ở Step 1 (Roadmap)

- Worker gửi HTTP webhook bất đồng bộ và ghi `delivery_attempts`
- Cơ chế retry với exponential backoff + jitter và xử lý `Retry-After`
- Lease lock / lease reaper khôi phục sự kiện kẹt ở `PROCESSING`
- API `POST /v1/events/{event_id}/replay` cho `DEAD_LETTERED` / `FAILED_PERMANENT`
- Tầng xử lý dữ liệu bằng AI (Phase 2 / `v2.0`)
