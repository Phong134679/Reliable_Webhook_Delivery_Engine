# Đặc tả Bước 1: Hợp đồng Đầu vào – Đầu ra (API & Data Contract)

Tài liệu này định nghĩa hợp đồng giao tiếp chuẩn cho **Reliable Webhook Delivery Engine** (`v1.0`) — một dịch vụ trung gian độc lập, đảm bảo tiếp nhận, lưu trữ bền vững, giao nhận qua HTTP webhook và truy vết trạng thái sự kiện giữa các hệ thống.

Mọi ví dụ dữ liệu trong tài liệu mang tính minh họa khái quát; cấu trúc hợp đồng không phụ thuộc vào một lĩnh vực nghiệp vụ hay tổ chức cụ thể.

## 1. Vai trò của các bên trong hợp đồng

* **Hệ thống nguồn (Producer):** Dịch vụ phát sinh sự kiện cần thông báo ra bên ngoài.
* **Delivery Engine (Hệ thống trung gian):** Tiếp nhận sự kiện, kiểm tra tính hợp lệ, chống trùng lặp, lưu trữ bền vững, thực hiện giao nhận và quản lý lịch sử thử lại.
* **Hệ thống đích (Consumer):** Dịch vụ nhận thông báo qua HTTP webhook tại địa chỉ do hệ thống nguồn chỉ định.
* **Đội vận hành (Operator):** Nhân sự hoặc công cụ nội bộ thực hiện tra cứu trạng thái, điều tra lỗi và kích hoạt gửi lại thủ công.

## 2. Hợp đồng 1: Hệ thống nguồn gửi sự kiện vào Engine

### `POST /v1/events`

Ghi nhận một sự kiện mới vào hàng đợi giao nhận bền vững.

#### Headers

| Header | Bắt buộc | Mô tả |
| :--- | :--- | :--- |
| `Content-Type` | Có | Giá trị `application/json`. |
| `Idempotency-Key` | Có | Định danh duy nhất do hệ thống nguồn sinh ra cho một sự kiện logic (khuyến nghị độ dài 1–128 ký tự). Dùng để ngăn tạo bản sao khi yêu cầu bị gửi lặp. |

#### Request Body

```json
{
  "event_type": "resource.updated",
  "occurred_at": "2026-12-28T12:00:00Z",
  "target_url": "https://consumer.example.com/webhooks/events",
  "payload": {
    "resource_id": "res_1024",
    "status": "completed",
    "metadata": {
      "reference": "REF-2026-001",
      "amount": 450000,
      "currency": "VND"
    }
  }
}
```

#### Quy tắc kiểm tra dữ liệu đầu vào

| Trường | Kiểu | Bắt buộc | Ràng buộc hợp lệ |
| :--- | :--- | :--- | :--- |
| `event_type` | `string` | Có | Không rỗng, tối đa 100 ký tự, định danh loại sự kiện theo quy ước nhất quán (ví dụ: `<domain>.<action>`). |
| `occurred_at` | `string` | Có | Chuỗi thời gian chuẩn ISO-8601 có múi giờ, thể hiện thời điểm sự kiện phát sinh tại hệ thống nguồn. |
| `target_url` | `string` | Có | URL hợp lệ dùng scheme `http://` hoặc `https://` (hệ thống vận hành cần có tùy chọn chặn dải IP nội bộ/loopback để giảm rủi ro SSRF). |
| `payload` | `object` | Có | Đối tượng JSON hợp lệ, giới hạn kích thước tối đa (mặc định khuyến nghị `256 KB`). |

#### Phản hồi từ Engine

1. **`202 Accepted` — Tiếp nhận mới thành công** *(chỉ trả về sau khi dữ liệu đã được ghi bền vững)*:

   ```json
   {
     "event_id": "evt_01J9X7K2M4P8Q",
     "idempotency_key": "src-key-0001",
     "status": "PENDING",
     "duplicate": false,
     "received_at": "2026-12-28T12:00:01Z"
   }
   ```
2. **`200 OK` — Trùng `Idempotency-Key` và cùng nội dung:** Không tạo bản ghi mới; trả về định danh và trạng thái hiện tại của sự kiện đã tồn tại.

   ```json
   {
     "event_id": "evt_01J9X7K2M4P8Q",
     "idempotency_key": "src-key-0001",
     "status": "SUCCEEDED",
     "duplicate": true,
     "received_at": "2026-12-28T12:00:01Z"
   }
   ```
3. **`409 Conflict` — Trùng `Idempotency-Key` nhưng khác nội dung (`event_type`, `target_url` hoặc `payload`):**

   ```json
   {
     "error_code": "IDEMPOTENCY_KEY_CONFLICT",
     "message": "Idempotency-Key đã được đăng ký với một nội dung sự kiện khác."
   }
   ```
4. **`400 Bad Request` / `422 Unprocessable Entity` — Dữ liệu không hợp lệ hoặc vượt giới hạn:**

   ```json
   {
     "error_code": "VALIDATION_ERROR",
     "message": "Yêu cầu không đạt điều kiện kiểm tra đầu vào.",
     "details": [
       { "field": "target_url", "reason": "URL phải sử dụng scheme http hoặc https hợp lệ." }
     ]
   }
   ```

## 3. Hợp đồng 2: Engine giao sự kiện tới hệ thống đích

### `POST <target_url>`

Thực thi bất đồng bộ bởi tiến trình xử lý nền (worker).

#### Headers

| Header | Bắt buộc | Mô tả |
| :--- | :--- | :--- |
| `Content-Type` | Có | Giá trị `application/json`. |
| `X-Event-Id` | Có | Định danh `event_id` duy nhất và **không đổi qua mọi lần thử lại**, cho phép hệ thống đích tự khử trùng lặp. |
| `X-Event-Type` | Có | Loại sự kiện (`event_type`) để hệ thống đích phân luồng nhanh. |
| `X-Attempt-Number` | Có | Số thứ tự lần gửi hiện tại (`1`, `2`, `3`...). |
| `X-Timestamp` | Có | Mốc thời gian thực hiện lần gửi (ISO-8601 hoặc Unix epoch). |
| `X-Webhook-Signature` | Khuyến nghị | Chữ ký `HMAC-SHA256` trên chuỗi `<timestamp>.<raw_body>` để hệ thống đích xác thực nguồn gửi và tính toàn vẹn dữ liệu. |

#### Request Body

```json
{
  "event_id": "evt_01J9X7K2M4P8Q",
  "event_type": "resource.updated",
  "occurred_at": "2026-12-28T12:00:00Z",
  "sent_at": "2026-12-28T12:00:02Z",
  "data": {
    "resource_id": "res_1024",
    "status": "completed",
    "metadata": {
      "reference": "REF-2026-001",
      "amount": 450000,
      "currency": "VND"
    }
  }
}
```

#### Quy ước phân loại phản hồi từ hệ thống đích

| Phản hồi / Tình huống | Phân loại | Hành vi bắt buộc của Engine |
| :--- | :--- | :--- |
| HTTP `2xx` | Thành công | Chuyển trạng thái sang `SUCCEEDED`, kết thúc vòng đời tự động. |
| HTTP `408`, `429`, `5xx`, timeout, lỗi kết nối/mạng | Lỗi tạm thời (*Transient*) | Chuyển sang `RETRY_WAIT` và hẹn `next_retry_at` theo chiến lược backoff + jitter (ưu tiên header `Retry-After` nếu có). Khi đạt ngưỡng `max_attempts`, chuyển sang `DEAD_LETTERED`. |
| Các mã `4xx` còn lại (`400`, `401`, `403`, `404`, `410`, `422`...) | Lỗi vĩnh viễn (*Permanent*) | Dừng gửi lại ngay, chuyển sang `FAILED_PERMANENT` và lưu lại lý do. |

## 4. Hợp đồng 3: Tra cứu trạng thái và lịch sử sự kiện

### `GET /v1/events/{event_id}`

Cung cấp góc nhìn đầy đủ cho công tác giám sát và điều tra sự cố.

#### Phản hồi thành công — `200 OK`

```json
{
  "event_id": "evt_01J9X7K2M4P8Q",
  "idempotency_key": "src-key-0001",
  "event_type": "resource.updated",
  "target_url": "https://consumer.example.com/webhooks/events",
  "status": "DEAD_LETTERED",
  "attempt_count": 3,
  "max_attempts": 3,
  "next_retry_at": null,
  "last_error": "HTTP 503: Service Unavailable",
  "created_at": "2026-12-28T12:00:01Z",
  "updated_at": "2026-12-28T12:01:15Z",
  "attempts": [
    {
      "attempt_no": 1,
      "started_at": "2026-12-28T12:00:02Z",
      "duration_ms": 142,
      "http_status": 503,
      "error_type": "TRANSIENT_HTTP",
      "error_message": "Service Unavailable"
    },
    {
      "attempt_no": 2,
      "started_at": "2026-12-28T12:00:12Z",
      "duration_ms": 3005,
      "http_status": null,
      "error_type": "TIMEOUT",
      "error_message": "Read timed out after 3000ms"
    },
    {
      "attempt_no": 3,
      "started_at": "2026-12-28T12:01:15Z",
      "duration_ms": 118,
      "http_status": 503,
      "error_type": "TRANSIENT_HTTP",
      "error_message": "Service Unavailable"
    }
  ]
}
```

Trả về `404 Not Found` nếu `event_id` không tồn tại.

#### Tập trạng thái vòng đời hợp lệ

| Trạng thái | Ý nghĩa |
| :--- | :--- |
| `PENDING` | Đã lưu trữ bền vững, sẵn sàng chờ tiến trình nền xử lý. |
| `PROCESSING` | Đang được đúng một tiến trình nền giữ khóa và thực thi. |
| `RETRY_WAIT` | Lần gửi gần nhất gặp lỗi tạm thời, đang chờ đến `next_retry_at`. |
| `SUCCEEDED` | Đã nhận phản hồi `2xx` từ hệ thống đích (trạng thái kết thúc). |
| `FAILED_PERMANENT` | Bị từ chối vĩnh viễn bởi lỗi `4xx`, đã dừng thử lại. |
| `DEAD_LETTERED` | Đã vượt ngưỡng `max_attempts`, chờ can thiệp thủ công hoặc gửi lại sau. |

## 5. Hợp đồng 4: Kích hoạt gửi lại thủ công (Replay)

### `POST /v1/events/{event_id}/replay`

Cho phép vận hành đưa một sự kiện đã dừng về lại hàng đợi sau khi nguyên nhân sự cố được khắc phục.

* **Điều kiện hợp lệ:** Sự kiện đang ở `DEAD_LETTERED` (hoặc `FAILED_PERMANENT` khi có xác nhận xử lý).
* **Quy tắc bảo toàn dữ liệu:** Chuyển trạng thái về `PENDING`, đặt lịch chạy ngay, cấp thêm lượt thử nhưng **giữ nguyên toàn bộ bản ghi `attempts` trước đó** (append-only).
* **Phản hồi:**
  * `202 Accepted` khi đưa lại vào hàng đợi thành công.
  * `404 Not Found` khi không tồn tại `event_id`.
  * `409 Conflict` khi sự kiện đang ở trạng thái không cho phép replay (`PENDING`, `PROCESSING`, `RETRY_WAIT`, `SUCCEEDED`).

## 6. Khả năng mở rộng sang Giai đoạn 2 (`v2.0` — Xử lý dữ liệu bằng AI)

Hợp đồng trên được thiết kế để có thể bổ sung khâu xử lý AI trước bước giao nhận mà **không phá vỡ các luồng sự kiện `v1.0` hiện có**:

* **Đầu vào (`POST /v1/events`):** Hệ thống nguồn gửi thêm các loại sự kiện chứa dữ liệu phi cấu trúc (ví dụ: văn bản tự do hoặc nội dung tài liệu thô) thông qua cùng cấu trúc chuẩn.
* **Đầu ra gửi tới hệ thống đích:** Sau khi AI hoàn tất trích xuất/phân loại và kết quả vượt qua bước kiểm tra cấu trúc (schema validation), nội dung chuẩn hóa được đặt trong trường `data`. Một trường tùy chọn `processing_metadata` có thể được đính kèm để phục vụ truy vết:

  ```json
  "processing_metadata": {
    "processor_type": "ai_extraction",
    "model": "<model-identifier>",
    "prompt_version": "<version-tag>",
    "tokens_used": 215
  }
  ```

## 7. Tiêu chí hoàn tất Bước 1

* Định dạng đầu vào, đầu ra và mã phản hồi cho cả 4 hợp đồng đã được thống nhất rõ ràng.
* Quy tắc khử trùng lặp đầu vào (`Idempotency-Key`) và đầu ra (`X-Event-Id`) không mâu thuẫn.
* Tập trạng thái vòng đời và bảng phân loại lỗi phản ánh đầy đủ các kịch bản vận hành thực tế.
* Hợp đồng đảm bảo tương thích ngược khi bổ sung tầng xử lý bất đồng bộ (bao gồm AI) ở giai đoạn sau.