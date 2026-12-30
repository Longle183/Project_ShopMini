# Shop Mini — Nền tảng Thương mại Điện tử Microservices

**Shop Mini** là hệ thống thương mại điện tử hiện đại xây dựng theo kiến trúc **Microservices** với **Java 21 / Spring Boot 3.4.5**, **Spring Cloud Gateway**, **MySQL 8**, **Redis 7**, **RabbitMQ 3**, và giao diện **React 18 + Vite + Nginx** bằng tiếng Việt (giá niêm yết theo **VNĐ**).

---

## 1. Kiến trúc hệ thống

Hệ thống tuân thủ nguyên tắc **Database-per-Service**, giao tiếp đồng bộ qua REST nội bộ cho các thao tác tức thời (giỏ hàng, giữ chỗ tồn kho, tạo phiên thanh toán) và giao tiếp bất đồng bộ qua **RabbitMQ** (Topic Exchange `shop.events`) cho các sự kiện nghiệp vụ (tạo đơn, xác nhận/thất bại thanh toán, cập nhật trạng thái đơn, thông báo người dùng).

```
[ React 18 SPA (Nginx :3000) ]
              │  /api/v1/**
              ▼
    [ API Gateway (:8080) ]   <── Xác thực JWT, gán X-User-Id / X-User-Roles, chặn /internal/**
      ├──► auth-service         (:8081) ──► MySQL (shop_auth_db)
      ├──► catalog-service      (:8082) ──► MySQL (shop_catalog_db)
      ├──► cart-service         (:8083) ──► Redis 7
      ├──► order-service        (:8084) ──► MySQL (shop_order_db)
      ├──► payment-service      (:8085) ──► MySQL (shop_payment_db)
      └──► notification-service (:8086) ──► MySQL (shop_notification_db)
                                                ▲
                              RabbitMQ (:5672 / UI :15672)
```

---

## 2. Danh sách 8 dịch vụ & Cổng mặc định

| # | Dịch vụ | Công nghệ | Cổng | Vai trò chính |
|---|---------|-----------|------|---------------|
| 1 | `frontend` | React 18, Vite, Nginx | `3000` | Giao diện mua sắm & bảng điều khiển quản trị, reverse proxy `/api/` |
| 2 | `api-gateway` | Spring Cloud Gateway | `8080` | Điểm vào duy nhất, kiểm tra JWT, định tuyến, chặn `/internal/**` |
| 3 | `auth-service` | Spring Boot, JPA, JWT | `8081` | Đăng ký, đăng nhập, refresh token, hồ sơ, sổ địa chỉ |
| 4 | `catalog-service` | Spring Boot, JPA | `8082` | Danh mục, thương hiệu, sản phẩm, biến thể, giữ/trừ/hoàn tồn kho |
| 5 | `cart-service` | Spring Boot, Redis | `8083` | Giỏ hàng theo người dùng trên Redis (TTL 30 ngày) |
| 6 | `order-service` | Spring Boot, JPA, RabbitMQ | `8084` | Đặt hàng COD/Online, mã giảm giá, vòng đời đơn hàng, hoàn tồn kho khi hủy |
| 7 | `payment-service` | Spring Boot, JPA, RabbitMQ | `8085` | Thanh toán mô phỏng (`mock-confirm`/`mock-fail`) & webhook PayOS |
| 8 | `notification-service` | Spring Boot, JPA, RabbitMQ | `8086` | Lắng nghe sự kiện RabbitMQ, lưu & quản lý thông báo trong ứng dụng |

Hạ tầng đi kèm trong Docker Compose:
- **MySQL 8.0**: cổng host `3307` → container `3306` (5 database riêng biệt tự khởi tạo)
- **Redis 7**: cổng `6379`
- **RabbitMQ 3 Management**: AMQP `5672`, giao diện quản trị `http://localhost:15672` (`shopmini` / `shopmini_pass`)

---

## 3. Khởi chạy nhanh với Docker Compose

### Yêu cầu
- Docker Desktop / Docker Engine + Docker Compose v2

### Khởi chạy toàn bộ hệ thống
```bash
cp .env.example .env   # (tùy chọn) tùy chỉnh biến môi trường
docker compose up -d --build
```

Kiểm tra trạng thái các container:
```bash
docker compose ps
```

Truy cập ứng dụng:
- **Cửa hàng & Quản trị (Frontend):** http://localhost:3000
- **API Gateway:** http://localhost:8080
- **RabbitMQ Management:** http://localhost:15672

Dừng hệ thống:
```bash
docker compose down        # giữ lại dữ liệu MySQL
docker compose down -v     # xóa cả volume dữ liệu để reset sạch
```

---

## 4. Dữ liệu mẫu có sẵn

Khi khởi chạy lần đầu, hệ thống tự động nạp sẵn dữ liệu mẫu:

### Tài khoản demo
| Vai trò | Email | Mật khẩu |
|---------|-------|----------|
| **Khách hàng** | `customer@shopmini.local` | `Customer@123` |
| **Quản trị viên** | `admin@shopmini.local` | `Admin@123` |

### Mã giảm giá mẫu
| Mã | Loại giảm | Chi tiết |
|----|-----------|----------|
| `SHOPMINI10` | Phần trăm | Giảm 10% (tối đa 200.000 ₫), áp dụng đơn từ 200.000 ₫ |
| `GIAM50K` | Cố định | Giảm trực tiếp 50.000 ₫, áp dụng đơn từ 150.000 ₫ |

---

## 5. Phát triển cục bộ (không cần build lại ảnh Frontend)

```bash
cd frontend
npm install
npm run dev
```
Vite dev server chạy tại `http://localhost:5173` và tự proxy `/api/**` sang `http://localhost:8080`.

Build & chạy kiểm thử backend bằng Maven:
```bash
mvn test
```

---

## 6. Lộ trình mở rộng (Phase 2)

- **Multi-vendor Marketplace:** Mở rộng `shopId` thành `shop-service` độc lập cho phép nhiều người bán quản lý gian hàng và đối soát doanh thu riêng.
- **Tìm kiếm nâng cao:** Tích hợp Elasticsearch / OpenSearch đồng bộ sự kiện từ `catalog-service` để tìm kiếm toàn văn có dấu/không dấu tiếng Việt và lọc đa tiêu chí.
- **Thanh toán & Vận chuyển thực tế:** Kích hoạt PayOS production (`PAYOS_ENABLED=true`), bổ sung VNPay/MoMo và tích hợp hãng vận chuyển (GHN, GHTK) tính phí ship động.
- **Quan sát hệ thống (Observability):** Tích hợp Distributed Tracing (OpenTelemetry + Zipkin/Jaeger), Prometheus + Grafana và tập trung log (ELK/Loki).
- **Bảo mật & Triển khai:** Rate limiting tại Gateway, CI/CD tự động và triển khai trên Kubernetes (Helm charts).


---

## CI/CD & Triển khai lên VPS

Dự án đã tích hợp sẵn **GitHub Actions CI/CD** (`.github/workflows/ci-cd.yml`) và cấu hình production (`docker-compose.prod.yml`):
- **CI:** Tự động chạy `mvn -B test` (8 modules Java 21), kiểm tra `docker compose config` và build React Vite (`npm run build`) trên mọi PR/push vào `main`.
- **CD:** Tự động SSH vào VPS, kéo code mới nhất và chạy `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build` (chỉ mở cổng `80` ra internet, khóa các cổng DB/internal về `127.0.0.1`).

Xem hướng dẫn cấu hình VPS & GitHub Secrets chi tiết tại: [docs/VPS_CICD_GUIDE.md](docs/VPS_CICD_GUIDE.md).
