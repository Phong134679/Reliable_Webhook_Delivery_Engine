# Cấu hình môi trường — Reliable Webhook Delivery Engine

Bản tóm tắt ngắn gọn các thành phần và tệp cấu hình của dự án, dùng để tra cứu nhanh khi cần kiểm tra hoặc xử lý sự cố môi trường.

## 1. Môi trường máy & IDE

* **Hệ điều hành:** Ubuntu (bản 26.04).
* **JDK:** OpenJDK 21 (`21.0.13`), đường dẫn `/usr/lib/jvm/java-1.21.0-openjdk-amd64` (đã dọn các phiên bản OpenJDK thừa). Biến môi trường `JAVA_HOME` khai báo trong `~/.bashrc`.
* **IDE chính:** IntelliJ IDEA, dự án tạo bằng trình sinh Spring Boot (`Gradle - Groovy`, `Java 21`, repository cục bộ đã được khởi tạo sẵn qua tùy chọn *Create Git repository*).
* **Thư mục dự án:** `~/projects/webhook-engine` (đường dẫn gọn, không dấu cách).
* **Công cụ quan sát bổ trợ:** DBeaver Community / Database tab trong IntelliJ (để xem tệp SQLite), `sqlite3`, Postman/Bruno hoặc `curl` (để kiểm thử API).

## 2. Bản đồ tệp cấu hình (mở đâu khi có lỗi)

| Tệp / Thư mục | Vai trò cấu hình | Khi nào cần mở kiểm tra |
| :--- | :--- | :--- |
| `~/.bashrc` | Khai báo `JAVA_HOME` và `PATH` của JDK 21 | Lệnh `java`/`javac` sai phiên bản hoặc không nhận biến môi trường |
| `build.gradle` | Phiên bản Spring Boot, Java toolchain, các thư viện (`web`, `validation`, `jdbc`, `flyway-core`, `sqlite-jdbc`, `test`) | Lỗi thiếu thư viện, xung đột dependency, hoặc IntelliJ báo đỏ sau khi thêm package |
| `gradlew` / `gradle/wrapper/` | Phiên bản Gradle đi kèm dự án | Lỗi build/khởi động Gradle khác nhau giữa các máy |
| `src/main/resources/application.yml` | Cổng chạy app (`8080`), profile (`dev`), đường dẫn SQLite (`./data/webhook-engine.db`), `PRAGMA` (WAL, `busy_timeout`, `foreign_keys`), `maximum-pool-size: 1`, cấu hình Flyway và mức log | App không khởi động được, sai cổng, lỗi `SQLITE_BUSY`, khóa ngoại không hoạt động, hoặc Flyway không chạy |
| `src/main/resources/db/migration/V1__init.sql` | Định nghĩa bảng `events`, `delivery_attempts` và các index | Lỗi schema, sai tên cột, thiếu ràng buộc `UNIQUE` hoặc index |
| `src/main/resources/db/migration/V2__seed_sample.sql` | Dữ liệu mẫu nạp tự động lần đầu (`evt_seed_0001`) | Thiếu dữ liệu mẫu khi dựng lại database từ đầu |
| `data/` | Chứa tệp cơ sở dữ liệu SQLite cục bộ (`webhook-engine.db`, cùng `-wal`/`-shm`) | Lỗi không mở được file DB (kiểm tra thư mục `data/` có tồn tại và có quyền ghi không) |
| `.gitignore` | Loại trừ tệp SQLite cục bộ, metadata IntelliJ (`.idea/`, `*.iml`), thư mục build (`build/`, `.gradle/`) và `.env` | Phát hiện tệp rác hoặc tệp DB cục bộ lọt vào lịch sử thay đổi |
| `File → Project Structure → Project` *(trong IntelliJ)* | SDK đang gán cho dự án | IntelliJ báo lỗi phiên bản Java dù terminal đã là JDK 21 |