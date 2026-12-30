# Hướng dẫn triển khai VPS & CI/CD (GitHub Actions)

Dự án **Shop Mini Microservices** đã được tích hợp sẵn pipeline CI/CD tự động tại `.github/workflows/ci-cd.yml` cùng cấu hình production bảo mật `docker-compose.prod.yml`.

## 1. Luồng hoạt động của CI/CD

- **Khi mở Pull Request hoặc push lên `main` (CI):**
  1. `ci-backend`: Cài JDK 21, chạy toàn bộ unit tests của 8 Maven modules (`mvn -B test`) và kiểm tra hợp lệ `docker-compose.yml` + `docker-compose.prod.yml`.
  2. `ci-frontend`: Cài Node 22, chạy `npm ci` và `npm run build` (Vite).
- **Khi `main` vượt qua cả 2 job CI (hoặc bấm Run workflow thủ công — CD):**
  3. `cd-deploy-vps`: SSH vào VPS → đồng bộ code mới nhất từ nhánh `main` → chạy `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build --remove-orphans` → dọn image thừa → kiểm tra healthcheck `API Gateway`.

---

## 2. Chuẩn bị VPS (Ubuntu / Debian — làm 1 lần duy nhất)

SSH vào VPS của bạn và chạy các lệnh sau để cài Docker, Docker Compose plugin, Git và mở tường lửa cổng 80/443:

```bash
# Cập nhật hệ thống & cài công cụ cơ bản
sudo apt-get update && sudo apt-get install -y git curl ca-certificates

# Cài Docker & Docker Compose v2
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER

# (Khuyến nghị cho VPS 2GB–4GB RAM) Tạo 4GB Swap để build Maven/Docker mượt
if [ ! -f /swapfile ]; then
  sudo fallocate -l 4G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
fi

# Mở cổng SSH (22) và Web (80, 443) nếu dùng UFW
sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
```

---

## 3. Tạo file `.env` bảo mật trên VPS

```bash
sudo mkdir -p /opt/shop-mini && sudo chown -R $USER:$USER /opt/shop-mini
cd /opt/shop-mini
git clone https://github.com/Longle183/Project_ShopMini.git .
cp .env.example .env
nano .env
```

Nên đổi các giá trị sau trong `.env` trên VPS:
- `FRONTEND_PORT=80`
- `MYSQL_ROOT_PASSWORD` & `MYSQL_PASSWORD`: mật khẩu mạnh riêng cho VPS
- `JWT_SECRET`: chuỗi ngẫu nhiên tối thiểu 32 ký tự (ví dụ tạo nhanh bằng `openssl rand -base64 48`)
- `CORS_ALLOWED_ORIGINS=http://<IP_VPS_CUA_BAN>` (hoặc `https://ten-mien-cua-ban.com`)

---

## 4. Cấu hình GitHub Secrets

Vào repo GitHub của bạn: **Settings → Secrets and variables → Actions → New repository secret**, thêm các biến sau:

| Secret Name | Bắt buộc | Ví dụ / Mô tả |
| :--- | :---: | :--- |
| `VPS_HOST` | Có | IP công khai hoặc domain của VPS (VD: `103.x.x.x`) |
| `VPS_USERNAME` | Có | Tài khoản SSH trên VPS (VD: `root` hoặc `ubuntu`) |
| `VPS_SSH_KEY` | Khuyên dùng | Nội dung Private Key SSH (dùng một trong hai: `VPS_SSH_KEY` hoặc `VPS_PASSWORD`) |
| `VPS_PASSWORD` | Tùy chọn | Mật khẩu SSH (nếu chưa cấu hình SSH Key) |
| `VPS_PORT` | Không | Cổng SSH (mặc định `22`) |
| `VPS_DEPLOY_PATH` | Không | Thư mục triển khai trên VPS (mặc định `/opt/shop-mini`) |

### Cách tạo nhanh SSH Key (nếu muốn dùng `VPS_SSH_KEY`)
Trên VPS:
```bash
ssh-keygen -t ed25519 -C "github-actions-shop-mini" -f ~/.ssh/github_actions -N ""
cat ~/.ssh/github_actions.pub >> ~/.ssh/authorized_keys
cat ~/.ssh/github_actions   # Copy toàn bộ đoạn này dán vào secret VPS_SSH_KEY
```

---

## 5. Kích hoạt Deploy & Kiểm tra

- Sau khi lưu GitHub Secrets, chỉ cần **push code lên `main`** hoặc vào tab **Actions → Shop Mini CI/CD → Run workflow**.
- Truy cập website tại: `http://<IP_VPS_CUA_BAN>`
- Kiểm tra log trực tiếp trên VPS:
  ```bash
  cd /opt/shop-mini
  docker compose -f docker-compose.yml -f docker-compose.prod.yml ps
  docker compose -f docker-compose.yml -f docker-compose.prod.yml logs -f api-gateway
  ```
- **Bảo mật:** Nhờ `docker-compose.prod.yml`, toàn bộ cổng nội bộ (MySQL, Redis, RabbitMQ và 6 backend services) chỉ lắng nghe trên `127.0.0.1` — chỉ duy nhất cổng `80` (Frontend Nginx + `/api/` reverse proxy) mở ra internet.
