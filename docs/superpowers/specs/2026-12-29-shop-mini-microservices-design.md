# Tài liệu Thiết kế — Shop Mini Microservices

**Ngày tạo:** 29/12/2026  
**Thư mục làm việc:** `c:\Users\acer\Desktop\Shop Mini`

---

## 1. Mục tiêu & Lý do xây dựng

Xây dựng **Shop Mini** — nền tảng thương mại điện tử cho dự án cá nhân theo kiến trúc **Microservices** chuẩn mực, gọn nhẹ bằng Java/Spring Boot.

- **Lý do:** Dự án cá nhân để thực hành và thể hiện các kỹ thuật Microservices thực tế bằng Java/Spring Boot (API Gateway, Database-per-Service, giao tiếp đồng bộ kết hợp bất đồng bộ qua RabbitMQ, đóng gói bằng Docker Compose) mà không bị quá tải tài nguyên như khi chạy ngay hơn 10 services đa gian hàng từ ngày đầu.
- **Chiến lược mở rộng 2 giai đoạn (Phase 1 → Phase 2):**
  - **Phase 1 (Shop Mini Cốt Lõi):** 6 microservices cốt lõi + API Gateway + React Frontend.
  - **Sẵn sàng cho Phase 2 (Đa gian hàng & tính năng nâng cao):** Đặt sẵn ranh giới nghiệp vụ rõ ràng, trường `shopId` mặc định và cơ chế sự kiện trên RabbitMQ để sau này có thể gắn thêm `shop-service`, `review-service`, `chat-service`, `shipment-service`, `return-service`, `analytics-service` mà **không cần đập đi xây lại Phase 1**.

---

## 2. Phạm vi: Làm gì, Chưa làm gì & Tránh gì

### Mục tiêu (Phase 1)
- Xây dựng các luồng thương mại điện tử cốt lõi thành **6 Spring Boot microservices** đứng sau **Spring Cloud API Gateway**.
- Áp dụng nghiêm ngặt **Database-per-Service**: mỗi service sở hữu database riêng, tuyệt đối không truy vấn chéo bảng của service khác.
- Kết hợp giao tiếp **đồng bộ (REST)** cho kiểm tra dữ liệu/giữ tồn kho và **bất đồng bộ (RabbitMQ)** cho xác nhận thanh toán, hoàn tồn kho khi hủy đơn và gửi thông báo.
- Xây dựng giao diện **React 18 + Vite** (cả trang mua sắm khách hàng lẫn trang Admin cơ bản) gọi API duy nhất qua API Gateway.
- Khởi chạy toàn hệ thống bằng một lệnh `docker compose up -d --build`, có giới hạn RAM cho JVM phù hợp máy cá nhân.
- Tích hợp sẵn dữ liệu mẫu (tài khoản Admin, Customer, Danh mục, Thương hiệu, Sản phẩm, Biến thể & Tồn kho) để chạy lên là dùng và demo được ngay.

### Chưa làm ở Phase 1 (Dành cho Phase 2)
- Quản lý đa gian hàng, thành viên shop, đối soát rút tiền (`shop-service`).
- Chat thời gian thực qua WebSocket (`chat-service`).
- Đánh giá sản phẩm & đánh giá shop (`review-service`).
- Đổi trả hàng, theo dõi vận đơn, audit log và dashboard thống kê doanh thu nâng cao (`return-service`, `shipment-service`, `analytics-service`).
- Kubernetes, Service Mesh (Istio) hoặc cụm Distributed Tracing (có thể bổ sung sau).

### Những điều tuyệt đối tránh (Anti-Goals)
- **Monolith đội lốt Microservice:** Các service dùng chung bảng DB hoặc JOIN chéo dữ liệu của nhau.
- **Chuỗi gọi đồng bộ mong manh:** Đặt hàng bị lỗi chỉ vì service gửi thông báo/email đang bận.
- **Ngốn RAM làm treo máy:** Chạy 7 container JVM không giới hạn bộ nhớ trên máy cá nhân.
- **Lộ thông tin nhạy cảm (Hardcoded secrets):** Tuyệt đối không đưa mật khẩu SMTP/PayOS/VPS thật vào mã nguồn; mọi cấu hình nhạy cảm phải đi qua biến môi trường (`.env`) với giá trị mặc định an toàn cho local.

---

## 3. Ràng buộc môi trường & Kỹ thuật

- **Công cụ trên máy hiện tại:** Có sẵn **Docker (`29.x`)** và **Node.js (`v22.x`)**, nhưng **chưa có JDK trong PATH**.
  - *Giải pháp:* Toàn bộ quá trình build, chạy unit test và chạy service Java sẽ thực hiện ổn định bên trong Docker (multi-stage `eclipse-temurin:21-jdk` → `eclipse-temurin:21-jre-alpine`).
- **Tối ưu tài nguyên máy cá nhân:** Dùng **1 container MySQL 8.0** nhưng tạo **5 database độc lập** (`shop_auth_db`, `shop_catalog_db`, `shop_order_db`, `shop_payment_db`, `shop_notification_db`), 1 container Redis, 1 container RabbitMQ, và cấu hình JVM `-Xms64m -Xmx256m` cho mỗi Spring Boot container.
- **Phiên bản framework (Đề xuất kỹ thuật):** Dùng **Java 21 + Spring Boot 3.4.x + Spring Cloud 2024.0.x** để đảm bảo độ ổn định tuyệt đối khi dùng Spring Cloud Gateway và Spring AMQP.

---

## 4. Các phương án đã cân nhắc

| Phương án | Tóm tắt | Đánh đổi | Quyết định |
|---|---|---|---|
| **Hướng A: Node.js + TypeScript Microservices** | 6 services Express/Fastify TS + Gateway + MySQL/Redis/RabbitMQ + React Vite | Chạy/test trực tiếp nhanh với Node v22 sẵn có, cực nhẹ RAM; không dùng hệ sinh thái Java/Spring Boot | Không chọn |
| **Hướng B: Java 21 + Spring Boot Microservices** | Spring Cloud Gateway + 6 services Spring Boot + MySQL (DB tách biệt) + Redis + RabbitMQ + React Vite | Thể hiện rõ kỹ năng Java/Spring Boot Microservices cho portfolio cá nhân; build/test Java qua Docker và cần giới hạn RAM JVM | **Người dùng chọn** |
| **Hướng C: Đa ngôn ngữ (Java + Node.js)** | Tách lõi bằng Java, service phụ bằng Node.js | Tăng độ phức tạp bảo trì không cần thiết cho dự án cá nhân 1 người | Loại |

---

## 5. Kiến trúc hệ thống (Phase 1)

```text
[ React 18 + Vite Frontend (Nginx :3000) ]
                    |
                    v  /api/v1/**
       [ API Gateway (Spring Cloud Gateway :8080) ]
        ├── /api/v1/auth/**, /api/v1/users/**, /api/v1/addresses/**      ──> auth-service (:8081)         [MySQL: shop_auth_db]
        ├── /api/v1/catalog/**, /products/**, /categories/**, /brands/** ──> catalog-service (:8082)      [MySQL: shop_catalog_db]
        ├── /api/v1/cart/**                                              ──> cart-service (:8083)         [Redis]
        ├── /api/v1/orders/**, /api/v1/coupons/**                        ──> order-service (:8084)        [MySQL: shop_order_db]
        ├── /api/v1/payments/**                                          ──> payment-service (:8085)      [MySQL: shop_payment_db]
        └── /api/v1/notifications/**                                     ──> notification-service (:8086) [MySQL: shop_notification_db]

                    [ RabbitMQ (Topic Exchange: shop.events) ]
       auth-service / order-service / payment-service  <──>  catalog-service / order-service / notification-service
```

### 5.1 Chi tiết từng Microservice

1. **`api-gateway` (Cổng `8080`)**
   - Cổng vào duy nhất cho Frontend và API client.
   - Xử lý CORS, định tuyến (routing) và **xác thực JWT tập trung** (HS256).
   - Các route công khai (đăng nhập, đăng ký, refresh token, xem danh sách/chi tiết sản phẩm, danh mục, thương hiệu, webhook PayOS) đi qua trực tiếp; các route cần đăng nhập sẽ được kiểm tra JWT và gắn header `X-User-Id`, `X-User-Email`, `X-User-Roles` gửi xuống service phía sau.
   - Các route `/api/v1/admin/**` kiểm tra quyền `ADMIN` ở cả Gateway lẫn service đích.

2. **`auth-service` (Cổng `8081`, DB: `shop_auth_db`)**
   - Đăng ký, đăng nhập, cấp phát & xoay vòng refresh token, đăng xuất, đổi mật khẩu.
   - Quản lý hồ sơ người dùng và sổ địa chỉ giao hàng (`/api/v1/addresses`).
   - Phân quyền (`CUSTOMER`, `ADMIN`) kèm dữ liệu mẫu (`admin@shopmini.local` / `Admin@123`, `customer@shopmini.local` / `Customer@123`).
   - Phát sự kiện `auth.user.registered` lên RabbitMQ.

3. **`catalog-service` (Cổng `8082`, DB: `shop_catalog_db`)**
   - Quản lý Danh mục (Category), Thương hiệu (Brand), Sản phẩm (Product), Biến thể sản phẩm (ProductVariant: SKU, giá, thuộc tính, ảnh) và Tồn kho (`stockQuantity`, `reservedQuantity`).
   - Hỗ trợ tìm kiếm, lọc theo danh mục/thương hiệu/khoảng giá/từ khóa và phân trang.
   - Cung cấp API nội bộ giữ/xác nhận/hoàn tồn kho (`/internal/inventory/reserve`, `/confirm`, `/release`) có khóa chống bán vượt tồn kho (overselling).
   - Lắng nghe sự kiện `order.cancelled` từ RabbitMQ để tự động hoàn tồn kho đã giữ.
   - Có sẵn trường `shopId` (mặc định `1L`) trên `Product` để mở rộng Phase 2.

4. **`cart-service` (Cổng `8083`, Lưu trữ: Redis)**
   - Lưu giỏ hàng theo từng người dùng trong Redis (`cart:{userId}`) với TTL 30 ngày.
   - Các thao tác: xem giỏ hàng, thêm sản phẩm, cập nhật số lượng, xóa món, xóa sạch giỏ.
   - Gọi đồng bộ `catalog-service` khi thêm/cập nhật để kiểm tra biến thể còn bán, còn hàng và lấy snapshot giá/tên/ảnh mới nhất.

5. **`order-service` (Cổng `8084`, DB: `shop_order_db`)**
   - Quản lý mã giảm giá (Coupon: Admin CRUD + kiểm tra hợp lệ theo % hoặc số tiền cố định, đơn tối thiểu, hạn dùng, lượt dùng).
   - Luồng đặt hàng:
     1. Lấy danh sách món từ `cart-service` (hoặc từ payload đặt hàng) và kiểm tra mã giảm giá nếu có.
     2. Gọi `catalog-service` để giữ tồn kho (atomic reserve).
     3. Tạo `Order` + `OrderItem` (lưu snapshot giá, tên, `shopId`) với trạng thái `CONFIRMED` (nếu thanh toán `COD`) hoặc `PENDING_PAYMENT` (nếu thanh toán `ONLINE`).
     4. Xóa giỏ hàng ở `cart-service` và gọi `payment-service` tạo bản ghi thanh toán.
     5. Phát sự kiện `order.created` lên RabbitMQ.
   - Quản lý vòng đời đơn hàng: `PENDING_PAYMENT` → `CONFIRMED` → `PROCESSING` → `SHIPPED` → `DELIVERED` hoặc `CANCELLED`.
   - Lắng nghe `payment.completed` (chuyển đơn sang `CONFIRMED`, xác nhận trừ tồn kho) và `payment.failed` (chuyển đơn sang `CANCELLED` và phát `order.cancelled` để hoàn tồn kho).

6. **`payment-service` (Cổng `8085`, DB: `shop_payment_db`)**
   - Quản lý giao dịch thanh toán (`PENDING`, `PAID`, `FAILED`, `CANCELLED`) cho phương thức `COD` và `ONLINE` (tương thích cấu trúc PayOS).
   - Mặc định bật **chế độ thanh toán Online mô phỏng (`PAYOS_ENABLED=false`)** để bạn dễ dàng bấm giả lập "Thanh toán thành công / Thất bại" ngay trên giao diện khi demo dự án cá nhân mà không cần tài khoản ngân hàng thật; đồng thời giữ sẵn endpoint webhook PayOS (`POST /api/v1/payments/webhook`) khi muốn bật PayOS thật.
   - Phát sự kiện `payment.completed` và `payment.failed` lên RabbitMQ.

7. **`notification-service` (Cổng `8086`, DB: `shop_notification_db`)**
   - Hoạt động hoàn toàn theo sự kiện (event-driven), lắng nghe: `auth.user.registered`, `order.created`, `order.cancelled`, `order.status.changed`, `payment.completed`, `payment.failed`.
   - Lưu thông báo trong ứng dụng theo từng user (`GET /api/v1/notifications`, đánh dấu đã đọc / đọc tất cả).
   - Mặc định ghi log email ra console; chỉ gửi email SMTP thật khi bật `MAIL_ENABLED=true` và cấu hình mật khẩu SMTP.

8. **`frontend` (Cổng `3000`, React 18 + Vite + Nginx)**
   - **Giao diện khách hàng:** Trang chủ / Danh sách sản phẩm (tìm kiếm, lọc danh mục/thương hiệu), Chi tiết sản phẩm (chọn biến thể, thêm vào giỏ), Giỏ hàng, Thanh toán (chọn địa chỉ, áp mã giảm giá, chọn COD hoặc Online mô phỏng), Lịch sử & Chi tiết đơn hàng, Chuông thông báo, Đăng nhập/Đăng ký/Tài khoản.
   - **Giao diện Admin cơ bản (hiện khi đăng nhập tài khoản `ADMIN`):** Quản lý Danh mục/Thương hiệu/Sản phẩm/Tồn kho, Quản lý Mã giảm giá, Cập nhật trạng thái đơn hàng.
   - Nginx phục vụ bản build tĩnh và reverse proxy `/api/` về `api-gateway:8080`.

---

## 6. Chuẩn giao tiếp & Hợp đồng dùng chung

- **Cấu trúc JSON phản hồi thống nhất (API Envelope):**
  ```json
  { "success": true, "message": "OK", "data": {}, "timestamp": "2026-12-29T08:00:00Z" }
  ```
- **Xử lý lỗi tập trung:** Mỗi service đều có `@RestControllerAdvice` trả về cấu trúc lỗi thống nhất với HTTP status chuẩn (`400`, `401`, `403`, `404`, `409`, `500`).
- **Cấu trúc sự kiện (RabbitMQ Topic Exchange `shop.events`):**
  ```json
  { "eventId": "uuid", "eventType": "order.created", "occurredAt": "ISO-8601", "payload": {} }
  ```
  - Các consumer phải xử lý an toàn khi nhận trùng sự kiện (idempotent).
- **Giám sát sức khỏe & Tài liệu API:** Mọi Spring Boot service đều mở `/actuator/health` cho Docker `healthcheck` và có Swagger UI tại `/swagger-ui.html`.
- **Ngôn ngữ & Tiền tệ (Đề xuất mặc định):** Giao diện người dùng, thông báo và dữ liệu mẫu dùng **tiếng Việt**; đơn vị tiền tệ là **VNĐ** (số nguyên / `BigDecimal` không lẻ thập phân, tương thích chuẩn PayOS).
- **Ảnh sản phẩm (Đề xuất mặc định cho Phase 1):** Lưu dưới dạng **URL ảnh ngoài** (không dựng thêm MinIO/upload file ở Phase 1 để giữ Docker Compose gọn nhẹ; có thể bổ sung upload file ở Phase 2).

### 6.1 Vòng đời Tồn kho, Hủy đơn & Thanh toán (Đề xuất mặc định)

- **Đơn `COD`:** Gọi `/internal/inventory/confirm` để trừ `stockQuantity` ngay khi đặt đơn (`CONFIRMED`). Bản ghi thanh toán trong `payment-service` ở trạng thái `PENDING` và tự động chuyển sang `PAID` khi `payment-service` nhận sự kiện `order.status.changed` (`DELIVERED`).
- **Đơn `ONLINE`:** Gọi `/internal/inventory/reserve` (tăng `reservedQuantity`) khi tạo đơn (`PENDING_PAYMENT`). Khi nhận `payment.completed`, gọi `/internal/inventory/confirm` để trừ hẳn tồn kho.
- **Hủy đơn hàng:** Cho phép hủy khi đơn ở trạng thái `PENDING_PAYMENT` hoặc `CONFIRMED`. Sự kiện `order.cancelled` kèm cờ trạng thái tồn kho (`RESERVED` hoặc `CONFIRMED`) để `catalog-service` tự động giải phóng `reservedQuantity` hoặc hoàn lại `stockQuantity` tương ứng. Nếu hủy đơn `ONLINE` đã thanh toán (`PAID`), bản ghi thanh toán chuyển sang `REFUND_PENDING` (chưa gọi API hoàn tiền ngân hàng thật ở Phase 1).
- **Phạm vi PayOS ở Phase 1:** Tập trung vào luồng **Thanh toán Online mô phỏng** (có nút giả lập Thành công / Thất bại trên UI để demo không cần tài khoản ngân hàng thật) kèm sẵn endpoint webhook tương thích PayOS (`POST /api/v1/payments/webhook` có xác thực chữ ký HMAC-SHA256). Tích hợp gọi API tạo link PayOS thật được tách thành cấu hình mở rộng khi có khóa thật.

---

## 7. Đảm bảo khả năng mở rộng lên Phase 2

Khi nâng cấp lên Phase 2 (đa gian hàng và các tính năng nâng cao):
- `Product` và `OrderItem` đã có sẵn `shopId` (mặc định `1L`), nên khi thêm `shop-service` không cần đập lại schema cũ.
- Exchange `shop.events` cho phép các service mới (`review-service`, `shipment-service`, `analytics-service`) đăng ký nhận sự kiện `order.created`, `order.status.changed`, `payment.completed` mà không cần sửa code của service Phase 1.
- `api-gateway` chỉ cần thêm route cho các prefix mới (`/api/v1/shops/**`, `/api/v1/reviews/**`, `/api/v1/chat/**`, `/api/v1/shipments/**`).

---

## 8. Phần để kỹ sư triển khai chủ động quyết định

- Cấu trúc Gradle/Maven (multi-project hay các project độc lập kèm `common-lib`) tối ưu cho Docker layer caching.
- Chi tiết cột, index trong JPA entity và script khởi tạo 5 database trong MySQL.
- Giao diện chi tiết, bố cục component và quản lý state trên React Frontend (theo phong cách thương mại điện tử hiện đại, gọn đẹp).
- Cấu trúc unit test và slice test (JUnit 5 + Mockito + H2) chạy nhanh bên trong Docker.
