# Kế hoạch triển khai — Shop Mini Microservices

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Xây dựng hoàn chỉnh nền tảng thương mại điện tử **Shop Mini** theo kiến trúc Microservices (Phase 1) gồm 6 Spring Boot microservices, Spring Cloud API Gateway, hạ tầng MySQL/Redis/RabbitMQ qua Docker Compose và giao diện React 18 + Vite tiếng Việt.

**Architecture:** Kiến trúc phân tán chuẩn **Database-per-Service** với Spring Cloud Gateway làm điểm vào duy nhất (xác thực JWT tập trung và truyền `X-User-Id`, `X-User-Email`, `X-User-Roles`). Giao tiếp đồng bộ qua Spring `RestClient` cho kiểm tra giỏ hàng/tồn kho/tạo thanh toán, kết hợp giao tiếp bất đồng bộ qua RabbitMQ Topic Exchange (`shop.events`) cho xác nhận thanh toán, hoàn tồn kho khi hủy đơn và thông báo.

**Tech Stack:** Java 21, Spring Boot 3.4.5, Spring Cloud 2024.0.1 (Gateway), Maven Multi-Module, MySQL 8.0, Redis 7, RabbitMQ 3, SpringDoc OpenAPI, JUnit 5 + Mockito + H2, React 18 + Vite 6 + Nginx, Docker Compose.

**Spec:** [2026-12-29-shop-mini-microservices-design.md](file:///c:/Users/acer/Desktop/Shop%20Mini/docs/superpowers/specs/2026-12-29-shop-mini-microservices-design.md)

## Global Constraints

- **Không có JDK trên máy local:** Toàn bộ build & test Java chạy qua Docker (`maven:3.9.9-eclipse-temurin-21-alpine`), runtime dùng `eclipse-temurin:21-jre-alpine` với `-Xms64m -Xmx256m`.
- **Database-per-Service nghiêm ngặt:** 1 container MySQL 8.0 chứa 5 database độc lập (`shop_auth_db`, `shop_catalog_db`, `shop_order_db`, `shop_payment_db`, `shop_notification_db`); không service nào truy cập DB của service khác.
- **Không ghi nguồn tham khảo & không hardcode secrets:** Không nhắc dự án ngoài trong code/tài liệu; mọi secret (JWT, DB, SMTP, PayOS) đi qua biến môi trường với giá trị mặc định an toàn cho local.
- **Ngôn ngữ & Tiền tệ:** Giao diện, dữ liệu mẫu và thông báo dùng **tiếng Việt**; giá bán dùng **VNĐ** (`BigDecimal` 0 chữ số thập phân / `long` VNĐ).
- **Sẵn sàng Phase 2:** `Product` và `OrderItem` có sẵn `shopId` mặc định `1L`; mọi sự kiện dùng `EventEnvelope` trên `shop.events`.
- **Ảnh sản phẩm Phase 1:** Lưu dưới dạng URL ảnh ngoài (không dựng MinIO/upload file).
- **API Envelope thống nhất:** `{ "success": true|false, "message": "...", "data": ..., "timestamp": "..." }`.

## Review Focus

1. **Bán vượt tồn kho (Overselling):** Yêu cầu giữ/trừ tồn kho vượt quá `stockQuantity - reservedQuantity` phải trả `409 Conflict` và không làm âm tồn kho (kiểm thử ở Task 3).
2. **Sự kiện RabbitMQ giao trùng (Duplicate Event Delivery):** Nhận trùng `eventId` cho `payment.completed`, `order.cancelled`, hoặc thông báo không được trừ/hoàn tồn kho 2 lần hay tạo thông báo trùng (kiểm thử ở Task 3, 5, 7).
3. **Leo thang quyền tại API Gateway:** User có role `CUSTOMER` gọi `/api/v1/admin/**` hoặc gửi thiếu/sai JWT trên route bảo vệ phải bị Gateway chặn ngay (`401`/`403`) và strip header `X-User-*` giả mạo từ client (kiểm thử ở Task 8).
4. **Hủy đơn sai trạng thái & Hoàn tồn kho đúng loại:** Hủy đơn đã `SHIPPED`/`DELIVERED` bị từ chối (`400 Bad Request`); hủy đơn `CONFIRMED` phải hoàn `stockQuantity` (khác với `PENDING_PAYMENT` chỉ giải phóng `reservedQuantity`) (kiểm thử ở Task 3 & Task 5).
5. **Webhook PayOS sai chữ ký HMAC:** Request webhook sai chữ ký HMAC-SHA256 phải bị `payment-service` từ chối `401 Unauthorized` và không phát `payment.completed` (kiểm thử ở Task 6).

---

## Cấu trúc thư mục dự án

```text
Shop Mini/
├── pom.xml                          # Maven Parent (Java 21, Spring Boot 3.4.5, Spring Cloud 2024.0.1)
├── .env.example
├── .gitignore
├── docker-compose.yml
├── README.md
├── docker/mysql/init/01-init-databases.sql
├── common-lib/                      # DTO/Envelope/Exception/JWT/Event contracts dùng chung
├── api-gateway/                     # Port 8080 - Spring Cloud Gateway + JWT Filter
├── auth-service/                    # Port 8081 - shop_auth_db
├── catalog-service/                 # Port 8082 - shop_catalog_db
├── cart-service/                    # Port 8083 - Redis
├── order-service/                   # Port 8084 - shop_order_db
├── payment-service/                 # Port 8085 - shop_payment_db
├── notification-service/            # Port 8086 - shop_notification_db
└── frontend/                        # Port 3000 - React 18 + Vite 6 + Nginx
```

---

### Task 1: Khởi tạo Maven Multi-Module, Hạ tầng DB Init & `common-lib`

**Files:**
- Create: `pom.xml`, `.gitignore`, `.env.example`
- Create: `docker/mysql/init/01-init-databases.sql`
- Create: `common-lib/pom.xml`
- Create: `common-lib/src/main/java/com/shopmini/common/dto/ApiResponse.java`
- Create: `common-lib/src/main/java/com/shopmini/common/event/EventEnvelope.java`
- Create: `common-lib/src/main/java/com/shopmini/common/event/ShopEvents.java`
- Create: `common-lib/src/main/java/com/shopmini/common/exception/AppException.java`
- Create: `common-lib/src/main/java/com/shopmini/common/exception/GlobalExceptionHandler.java`
- Create: `common-lib/src/main/java/com/shopmini/common/security/UserContextHeaders.java`
- Create: `common-lib/src/main/java/com/shopmini/common/security/JwtTokenService.java`
- Test: `common-lib/src/test/java/com/shopmini/common/security/JwtTokenServiceTest.java`

**Interfaces:**
- Produces:
  - `ApiResponse.ok(T data, String message)` / `ApiResponse.error(String message)`
  - `EventEnvelope<T>(String eventId, String eventType, Instant occurredAt, T payload)`
  - `ShopEvents` constants: `EXCHANGE = "shop.events"`, routing keys `USER_REGISTERED = "auth.user.registered"`, `ORDER_CREATED = "order.created"`, `ORDER_CANCELLED = "order.cancelled"`, `ORDER_STATUS_CHANGED = "order.status.changed"`, `PAYMENT_COMPLETED = "payment.completed"`, `PAYMENT_FAILED = "payment.failed"`
  - `UserContextHeaders`: `USER_ID = "X-User-Id"`, `USER_EMAIL = "X-User-Email"`, `USER_ROLES = "X-User-Roles"`
  - `JwtTokenService`: `generateAccessToken(Long userId, String email, List<String> roles)`, `parseClaims(String token)`, `isValid(String token)`
  - `AppException(HttpStatus status, String message)`

- [ ] **Step 1: Khởi tạo Git repo, `pom.xml` gốc, `.gitignore`, `.env.example`, và `docker/mysql/init/01-init-databases.sql`**
  - Script SQL tạo 5 database (`shop_auth_db`, `shop_catalog_db`, `shop_order_db`, `shop_payment_db`, `shop_notification_db`) và cấp quyền cho `shopmini_user`.
- [ ] **Step 2: Viết failing test `JwtTokenServiceTest` kiểm tra tạo/giải mã access token (userId, email, roles) và từ chối token hết hạn/sai chữ ký**
- [ ] **Step 3: Implement `common-lib` (`ApiResponse`, `EventEnvelope`, `ShopEvents`, `AppException`, `GlobalExceptionHandler`, `UserContextHeaders`, `JwtTokenService`)**
- [ ] **Step 4: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl common-lib`
  - Expected: `BUILD SUCCESS`, tất cả test `JwtTokenServiceTest` PASS.
- [ ] **Step 5: Commit**
  - `git add . && git commit -m "chore: scaffold maven multi-module and common-lib"`

---

### Task 2: `auth-service` (Xác thực, Phân quyền & Địa chỉ giao hàng)

**Files:**
- Create: `auth-service/pom.xml`, `auth-service/Dockerfile`, `auth-service/src/main/resources/application.yml`
- Create: `auth-service/src/main/java/com/shopmini/auth/AuthServiceApplication.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/entity/{User,RefreshToken,Address,Role}.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/repository/{UserRepository,RefreshTokenRepository,AddressRepository}.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/dto/*.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/service/{AuthService,AddressService}.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/controller/{AuthController,UserController,AddressController}.java`
- Create: `auth-service/src/main/java/com/shopmini/auth/config/{SecurityConfig,RabbitConfig,AuthDataSeeder}.java`
- Test: `auth-service/src/test/java/com/shopmini/auth/service/AuthServiceTest.java`

**Interfaces:**
- Consumes: `common-lib` (`ApiResponse`, `JwtTokenService`, `EventEnvelope`, `ShopEvents`, `UserContextHeaders`)
- Produces:
  - `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`
  - `GET /api/v1/users/me`, `PUT /api/v1/users/me`, `PUT /api/v1/users/me/password`
  - `GET/POST/PUT/DELETE /api/v1/addresses/**`
  - RabbitMQ event `auth.user.registered` payload `{ userId, email, fullName }`

- [ ] **Step 1: Viết failing unit test `AuthServiceTest`**
  - Kiểm tra: đăng ký mới hash BCrypt + phát `auth.user.registered`, đăng ký trùng email trả `409 Conflict`, đăng nhập đúng trả access + refresh token, xoay vòng refresh token thu hồi token cũ.
- [ ] **Step 2: Implement entities, repositories, services, controllers, `AuthDataSeeder` (`admin@shopmini.local` / `Admin@123`, `customer@shopmini.local` / `Customer@123`), và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl auth-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add auth-service pom.xml && git commit -m "feat(auth): implement auth-service with jwt, rbac and addresses"`

---

### Task 3: `catalog-service` (Danh mục, Thương hiệu, Sản phẩm, Biến thể & Tồn kho)

**Files:**
- Create: `catalog-service/pom.xml`, `catalog-service/Dockerfile`, `catalog-service/src/main/resources/application.yml`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/CatalogServiceApplication.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/entity/{Category,Brand,Product,ProductVariant,InventoryReservation}.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/repository/*.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/dto/*.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/service/{CatalogService,InventoryService}.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/messaging/OrderCancelledConsumer.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/controller/{CatalogController,AdminCatalogController,InternalInventoryController}.java`
- Create: `catalog-service/src/main/java/com/shopmini/catalog/config/{RabbitConfig,CatalogDataSeeder}.java`
- Test: `catalog-service/src/test/java/com/shopmini/catalog/service/InventoryServiceTest.java`

**Interfaces:**
- Consumes: `common-lib`, RabbitMQ event `order.cancelled` (`{ orderId, inventoryMode: "RESERVED"|"CONFIRMED", items: [{ variantId, quantity }] }`)
- Produces:
  - Public: `GET /api/v1/categories`, `GET /api/v1/brands`, `GET /api/v1/products` (filter `keyword`, `categoryId`, `brandId`, `minPrice`, `maxPrice`, pagination), `GET /api/v1/products/{id}`
  - Admin: `POST/PUT/DELETE /api/v1/admin/categories/**`, `/api/v1/admin/brands/**`, `/api/v1/admin/products/**`, `PATCH /api/v1/admin/variants/{id}/stock`
  - Internal: `GET /internal/variants/{id}`, `POST /internal/inventory/reserve`, `POST /internal/inventory/confirm`, `POST /internal/inventory/release`, `POST /internal/inventory/restock`

- [ ] **Step 1: Viết failing unit test `InventoryServiceTest`**
  - Kiểm tra:
    - Reserve thành công tăng `reservedQuantity`; vượt tồn kho khả dụng trả `409 Conflict` (Review Focus #1).
    - Confirm chuyển từ `reservedQuantity` sang trừ `stockQuantity` (hoặc trừ thẳng cho COD).
    - Xử lý `order.cancelled` theo `RESERVED` (release) vs `CONFIRMED` (restock) và bỏ qua khi nhận trùng `orderId` đã hoàn (Review Focus #2 & #4).
- [ ] **Step 2: Implement entities (`Product.shopId = 1L`, giá VNĐ), repositories (`@Lock(PESSIMISTIC_WRITE)`), `CatalogService`, `InventoryService`, `OrderCancelledConsumer`, `CatalogDataSeeder` (4 danh mục, 4 thương hiệu, 8+ sản phẩm tiếng Việt có biến thể & ảnh URL), controllers và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl catalog-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add catalog-service pom.xml && git commit -m "feat(catalog): implement catalog-service with inventory locking and seeder"`

---

### Task 4: `cart-service` (Giỏ hàng lưu trữ Redis)

**Files:**
- Create: `cart-service/pom.xml`, `cart-service/Dockerfile`, `cart-service/src/main/resources/application.yml`
- Create: `cart-service/src/main/java/com/shopmini/cart/CartServiceApplication.java`
- Create: `cart-service/src/main/java/com/shopmini/cart/dto/{CartDto,CartItemDto,AddToCartRequest,UpdateCartItemRequest,CatalogVariantDto}.java`
- Create: `cart-service/src/main/java/com/shopmini/cart/client/CatalogClient.java`
- Create: `cart-service/src/main/java/com/shopmini/cart/service/CartService.java`
- Create: `cart-service/src/main/java/com/shopmini/cart/controller/{CartController,InternalCartController}.java`
- Create: `cart-service/src/main/java/com/shopmini/cart/config/RedisConfig.java`
- Test: `cart-service/src/test/java/com/shopmini/cart/service/CartServiceTest.java`

**Interfaces:**
- Consumes: `catalog-service` (`GET /internal/variants/{id}`), `UserContextHeaders`
- Produces:
  - `GET /api/v1/cart`, `POST /api/v1/cart/items`, `PUT /api/v1/cart/items/{variantId}`, `DELETE /api/v1/cart/items/{variantId}`, `DELETE /api/v1/cart`
  - Internal: `GET /internal/cart/{userId}`, `DELETE /internal/cart/{userId}`

- [ ] **Step 1: Viết failing unit test `CartServiceTest`**
  - Kiểm tra: thêm sản phẩm gọi `CatalogClient` lấy giá/tên/ảnh & kiểm tra tồn kho, cộng dồn số lượng khi thêm trùng biến thể, từ chối `409 Conflict` khi vượt tồn kho, tính đúng `totalAmount` VNĐ.
- [ ] **Step 2: Implement `CatalogClient` (`RestClient` có connect/read timeout), `CartService` (Redis JSON + TTL 30 ngày), controllers và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl cart-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add cart-service pom.xml && git commit -m "feat(cart): implement redis-backed cart-service"`

---

### Task 5: `order-service` (Mã giảm giá & Vòng đời Đơn hàng)

**Files:**
- Create: `order-service/pom.xml`, `order-service/Dockerfile`, `order-service/src/main/resources/application.yml`
- Create: `order-service/src/main/java/com/shopmini/order/OrderServiceApplication.java`
- Create: `order-service/src/main/java/com/shopmini/order/entity/{Coupon,Order,OrderItem,OrderStatus,PaymentMethod,DiscountType}.java`
- Create: `order-service/src/main/java/com/shopmini/order/repository/{CouponRepository,OrderRepository}.java`
- Create: `order-service/src/main/java/com/shopmini/order/dto/*.java`
- Create: `order-service/src/main/java/com/shopmini/order/client/{CatalogClient,CartClient,PaymentClient}.java`
- Create: `order-service/src/main/java/com/shopmini/order/service/{CouponService,OrderService}.java`
- Create: `order-service/src/main/java/com/shopmini/order/messaging/PaymentEventConsumer.java`
- Create: `order-service/src/main/java/com/shopmini/order/controller/{OrderController,CouponController,AdminOrderController,AdminCouponController}.java`
- Create: `order-service/src/main/java/com/shopmini/order/config/{RabbitConfig,OrderDataSeeder}.java`
- Test: `order-service/src/test/java/com/shopmini/order/service/OrderServiceTest.java`

**Interfaces:**
- Consumes: `catalog-service` (`/internal/inventory/**`), `cart-service` (`/internal/cart/{userId}`), `payment-service` (`POST /internal/payments`), RabbitMQ `payment.completed` & `payment.failed`
- Produces:
  - Customer: `POST /api/v1/orders`, `GET /api/v1/orders`, `GET /api/v1/orders/{id}`, `POST /api/v1/orders/{id}/cancel`, `POST /api/v1/coupons/validate`
  - Admin: `GET /api/v1/admin/orders`, `PATCH /api/v1/admin/orders/{id}/status`, `GET/POST/PUT/DELETE /api/v1/admin/coupons/**`
  - RabbitMQ events: `order.created`, `order.cancelled`, `order.status.changed`

- [ ] **Step 1: Viết failing unit test `OrderServiceTest`**
  - Kiểm tra:
    - Đặt đơn `COD` trừ tồn kho ngay (`confirm`) và tạo đơn trạng thái `CONFIRMED`; đặt đơn `ONLINE` gọi `reserve` và tạo đơn `PENDING_PAYMENT`.
    - Áp mã giảm giá đúng (phần trăm & cố định, kiểm tra hạn dùng/đơn tối thiểu/lượt dùng).
    - Hủy đơn `PENDING_PAYMENT` phát `order.cancelled` với `inventoryMode = RESERVED`; hủy đơn `CONFIRMED` phát `inventoryMode = CONFIRMED`; hủy đơn `SHIPPED`/`DELIVERED` trả `400 Bad Request` (Review Focus #4).
    - Nhận `payment.completed` trùng lần 2 không gọi `confirm` lần nữa (idempotent — Review Focus #2).
- [ ] **Step 2: Implement entities (`OrderItem.shopId = 1L`), repositories, REST clients, `CouponService`, `OrderService`, `PaymentEventConsumer`, `OrderDataSeeder` (2 mã giảm giá mẫu `SHOPMINI10`, `GIAM50K`), controllers và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl order-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add order-service pom.xml && git commit -m "feat(order): implement order-service with coupons and saga events"`

---

### Task 6: `payment-service` (Thanh toán COD, Online mô phỏng & Webhook PayOS)

**Files:**
- Create: `payment-service/pom.xml`, `payment-service/Dockerfile`, `payment-service/src/main/resources/application.yml`
- Create: `payment-service/src/main/java/com/shopmini/payment/PaymentServiceApplication.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/entity/{Payment,PaymentStatus,PaymentMethod}.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/repository/PaymentRepository.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/dto/*.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/service/{PaymentService,PayOSSignatureVerifier}.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/messaging/OrderEventConsumer.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/controller/{PaymentController,InternalPaymentController}.java`
- Create: `payment-service/src/main/java/com/shopmini/payment/config/RabbitConfig.java`
- Test: `payment-service/src/test/java/com/shopmini/payment/service/PaymentServiceTest.java`

**Interfaces:**
- Consumes: `common-lib`, RabbitMQ `order.status.changed` (để chuyển `COD` sang `PAID` khi `DELIVERED`) và `order.cancelled` (để chuyển `PAID` → `REFUND_PENDING`, `PENDING` → `CANCELLED`)
- Produces:
  - Internal: `POST /internal/payments`
  - Public/Customer: `GET /api/v1/payments/order/{orderId}`, `POST /api/v1/payments/{id}/mock-confirm`, `POST /api/v1/payments/{id}/mock-fail`, `POST /api/v1/payments/webhook` (PayOS HMAC-SHA256)
  - RabbitMQ events: `payment.completed`, `payment.failed`

- [ ] **Step 1: Viết failing unit test `PaymentServiceTest`**
  - Kiểm tra:
    - Mock confirm chuyển `PENDING` → `PAID` và phát `payment.completed`; gọi lại lần 2 là idempotent.
    - Webhook PayOS sai chữ ký HMAC-SHA256 trả `401 Unauthorized` và không phát sự kiện (Review Focus #5).
    - Nhận `order.status.changed` (`DELIVERED`) chuyển thanh toán `COD` sang `PAID`; nhận `order.cancelled` cho đơn Online đã `PAID` chuyển sang `REFUND_PENDING`.
- [ ] **Step 2: Implement entities, `PayOSSignatureVerifier`, `PaymentService`, `OrderEventConsumer`, controllers và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl payment-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add payment-service pom.xml && git commit -m "feat(payment): implement payment-service with mock checkout and payos webhook"`

---

### Task 7: `notification-service` (Thông báo Event-Driven)

**Files:**
- Create: `notification-service/pom.xml`, `notification-service/Dockerfile`, `notification-service/src/main/resources/application.yml`
- Create: `notification-service/src/main/java/com/shopmini/notification/NotificationServiceApplication.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/entity/Notification.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/repository/NotificationRepository.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/service/NotificationService.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/messaging/ShopEventConsumer.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/controller/NotificationController.java`
- Create: `notification-service/src/main/java/com/shopmini/notification/config/RabbitConfig.java`
- Test: `notification-service/src/test/java/com/shopmini/notification/service/NotificationServiceTest.java`

**Interfaces:**
- Consumes: RabbitMQ `shop.events` (`auth.user.registered`, `order.created`, `order.cancelled`, `order.status.changed`, `payment.completed`, `payment.failed`)
- Produces:
  - `GET /api/v1/notifications`, `PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all`

- [ ] **Step 1: Viết failing unit test `NotificationServiceTest`**
  - Kiểm tra: tạo thông báo tiếng Việt theo sự kiện và bỏ qua khi nhận trùng `eventId` (Review Focus #2).
- [ ] **Step 2: Implement `Notification` (unique `eventId` + `userId`), `NotificationService` (ghi log email mặc định, gửi SMTP khi `MAIL_ENABLED=true`), `ShopEventConsumer`, `NotificationController` và `Dockerfile`**
- [ ] **Step 3: Chạy test trong Docker Maven**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test -pl notification-service -am`
  - Expected: `BUILD SUCCESS`.
- [ ] **Step 4: Commit**
  - `git add notification-service pom.xml && git commit -m "feat(notification): implement event-driven notification-service"`

---

### Task 8: `api-gateway` & `docker-compose.yml` (Định tuyến, Xác thực JWT & Điều phối)

**Files:**
- Create: `api-gateway/pom.xml`, `api-gateway/Dockerfile`, `api-gateway/src/main/resources/application.yml`
- Create: `api-gateway/src/main/java/com/shopmini/gateway/ApiGatewayApplication.java`
- Create: `api-gateway/src/main/java/com/shopmini/gateway/filter/JwtAuthenticationGatewayFilter.java`
- Create: `api-gateway/src/main/java/com/shopmini/gateway/config/CorsConfig.java`
- Create: `docker-compose.yml`
- Test: `api-gateway/src/test/java/com/shopmini/gateway/filter/JwtAuthenticationGatewayFilterTest.java`

**Interfaces:**
- Consumes: `common-lib` (`JwtTokenService`, `UserContextHeaders`)
- Produces: Cổng `8080` định tuyến toàn bộ `/api/v1/**` tới 6 microservices; hạ tầng Docker Compose gồm `mysql`, `redis`, `rabbitmq`, `api-gateway`, 6 backend services.

- [ ] **Step 1: Viết failing unit test `JwtAuthenticationGatewayFilterTest`**
  - Kiểm tra: route public đi qua và bị strip header `X-User-*` giả mạo; route protected thiếu token trả `401`; route `/api/v1/admin/**` với token role `CUSTOMER` trả `403` (Review Focus #3); token hợp lệ gắn đúng `X-User-Id`, `X-User-Email`, `X-User-Roles`.
- [ ] **Step 2: Implement `api-gateway` (routes, `JwtAuthenticationGatewayFilter`, CORS, `Dockerfile`) và `docker-compose.yml` (có `healthcheck` và `JAVA_OPTS=-Xms64m -Xmx256m`)**
- [ ] **Step 3: Chạy test toàn bộ Maven multi-module trong Docker**
  - Run: `docker run --rm -v "${PWD}:/workspace" -v shopmini_m2:/root/.m2 -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn test`
  - Expected: `BUILD SUCCESS` trên tất cả 8 modules (`common-lib`, `api-gateway`, 6 services).
- [ ] **Step 4: Commit**
  - `git add api-gateway docker-compose.yml pom.xml && git commit -m "feat(gateway): add spring cloud gateway and docker-compose orchestration"`

---

### Task 9: `frontend` (React 18 + Vite + Nginx), Tài liệu `README.md` & Kiểm thử End-to-End

**Files:**
- Create: `frontend/package.json`, `frontend/vite.config.js`, `frontend/index.html`, `frontend/nginx.conf`, `frontend/Dockerfile`
- Create: `frontend/src/{main.jsx,App.jsx,index.css}`
- Create: `frontend/src/api/client.js` (Axios/Fetch wrapper tự gắn Bearer token + refresh token qua `/api/v1`)
- Create: `frontend/src/context/{AuthContext.jsx,CartContext.jsx}`
- Create: `frontend/src/components/{Navbar.jsx,ProductCard.jsx,MockPaymentModal.jsx}`
- Create: `frontend/src/pages/{HomePage.jsx,ProductDetailPage.jsx,CartPage.jsx,CheckoutPage.jsx,OrdersPage.jsx,NotificationsPage.jsx,LoginPage.jsx,RegisterPage.jsx,ProfilePage.jsx,AdminPage.jsx}`
- Modify: `docker-compose.yml` (thêm service `frontend` cổng `3000:80`)
- Create: `README.md`

**Interfaces:**
- Consumes: `api-gateway` (`/api/v1/**`)

- [ ] **Step 1: Khởi tạo dự án React 18 + Vite trong `frontend/`, cài dependencies (`react-router-dom`, `lucide-react`) và dựng giao diện tiếng Việt hiện đại (Storefront + Checkout COD/Online mô phỏng + Admin)**
- [ ] **Step 2: Build kiểm tra frontend**
  - Run: `cd frontend; npm run build`
  - Expected: `dist/` build thành công không lỗi.
- [ ] **Step 3: Cập nhật `docker-compose.yml` thêm `frontend` và viết `README.md` hướng dẫn chạy, danh sách cổng, tài khoản mẫu và lộ trình mở rộng Phase 2**
- [ ] **Step 4: Kiểm thử End-to-End bằng Docker Compose**
  - Run: `docker compose up -d --build` và kiểm tra `/actuator/health`, luồng Đăng nhập → Xem sản phẩm → Thêm giỏ hàng → Đặt đơn COD & Online mô phỏng → Xem thông báo → Admin cập nhật đơn hàng.
- [ ] **Step 5: Commit**
  - `git add frontend docker-compose.yml README.md && git commit -m "feat(frontend): add react storefront, admin ui and e2e docker setup"`
