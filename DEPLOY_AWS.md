# Hướng dẫn Deploy E-Learning lên AWS EC2 (Tiết kiệm tối đa — \$0 Free Plan)

Tài liệu này hướng dẫn triển khai toàn bộ dự án (**Frontend + Backend Spring Boot + MySQL + Redis + Nginx**) lên **1 máy chủ AWS EC2 duy nhất** bằng Docker Compose, đảm bảo tối ưu cho máy **1GB RAM (`t3.micro`)** và tránh tối đa các khoản phí phát sinh.

---

## Bước 1: Bảo vệ chi phí trên AWS (Làm trước tiên!)

1. Đăng nhập **AWS Console** → vào **Billing and Cost Management**.
2. Kiểm tra mục **Free Tier / Credits**: xác nhận tài khoản đang ở **Free Plan** (không tự trừ tiền thẻ) và xem số Credit còn lại.
3. Tạo cảnh báo chi phí (đồng thời có thể hoàn thành nhiệm vụ nhận thêm Credit):
   - Vào **Budgets → Create budget → Use a template (simplified) → Zero spend budget**.
   - Nhập email của bạn → bấm **Create budget**.

---

## Bước 2: Tạo EC2 Instance

1. Chọn Region gần Việt Nam: **Asia Pacific (Singapore) `ap-southeast-1`**.
2. Vào **EC2 → Launch instance**:
   - **Name:** `elearning-server`
   - **OS Image (AMI):** **Ubuntu Server 24.04 LTS** (hoặc 22.04 LTS) — chọn loại có chữ *Free tier eligible*.
   - **Instance type:** `t3.micro` (2 vCPU, 1GB RAM) — hoặc `t3.small` (2GB RAM) nếu bạn muốn chạy dư dả hơn bằng quỹ Credit.
   - **Key pair:** Tạo mới (`.pem` cho Mac/Linux/PowerShell OpenSSH) và tải về cất kỹ.
   - **Network settings (Security Group):**
     - Tick **Allow SSH traffic from** → chọn **My IP**.
     - Tick **Allow HTTP traffic from the internet (port 80)**.
     - Tick **Allow HTTPS traffic from the internet (port 443)** (dự phòng khi gắn tên miền/SSL sau này).
     - **KHÔNG** mở cổng `3307`, `6379`, `8080`.
   - **Configure storage:** `20 GiB` (hoặc `25 GiB`) `gp3`.
3. Bấm **Launch instance**.
4. *(Lưu ý chi phí)* **Không tạo thêm Elastic IP** nếu không cần thiết — dùng **Public IPv4 address** có sẵn của EC2.

---

## Bước 3: Kết nối SSH và cài đặt môi trường trên EC2

Trên máy Windows (PowerShell), kết nối vào EC2 (thay đường dẫn `.pem` và IP của bạn):

```powershell
ssh -i "duong-dan-toi-key.pem" ubuntu@<PUBLIC-IP-EC2>
```

### 3.1. Tạo 2GB Swap (Bắt buộc nếu dùng `t3.micro` 1GB RAM)
Giúp lúc build Maven và chạy cùng lúc 4 container không bị sập vì hết RAM:

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
free -h
```

### 3.2. Cài Docker & Docker Compose

```bash
sudo apt update && sudo apt upgrade -y
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
newgrp docker

# Kiểm tra
docker --version
docker compose version
```

---

## Bước 4: Tải code và cấu hình `.env`

```bash
git clone -b deploy/aws-docker <URL-REPO-GITHUB-CUA-BAN> elearning
cd elearning

cp .env.example .env
nano .env
```

Trong file `.env`, **bắt buộc đổi**:
- `DB_PASSWORD`: mật khẩu mạnh (không để mặc định).
- `JWT_SIGNER_KEY`: chuỗi ngẫu nhiên **tối thiểu 64 ký tự** (có thể sinh nhanh bằng lệnh `openssl rand -hex 48`).
- `CLOUDINARY_*` và `SEPAY_WEBHOOK_API_KEY`: điền nếu dùng upload thật / SePay thật.

Lưu file trong `nano`: nhấn `Ctrl + O` → `Enter` → `Ctrl + X`.

---

## Bước 5: Khởi chạy toàn bộ hệ thống

```bash
docker compose up -d --build
```

*(Lần đầu build Spring Boot mất khoảng 2–5 phút. Theo dõi log khởi động bằng lệnh:)*

```bash
docker compose logs -f backend
```

Khi thấy dòng `Started ElearningApplication in ... seconds` là Backend đã chạy xong!

---

## Bước 6: Khởi tạo bảng `role` (chỉ chạy 1 lần đầu)

Chạy script khởi tạo 3 vai trò `ADMIN`, `TEACHER`, `STUDENT`:

```bash
docker exec -i elearning-mysql mysql -uroot -p"<DB_PASSWORD_TRONG_ENV>" elearning_db1 < Elearning/src/main/resources/sql/init_roles.sql
```

*(Tùy chọn)* Nếu muốn nạp dữ liệu mẫu demo:

```bash
docker exec -i elearning-mysql mysql -uroot -p"<DB_PASSWORD_TRONG_ENV>" elearning_db1 < Elearning/src/main/resources/sql/seed_demo_data.sql
```

---

## Bước 7: Truy cập Website

Mở trình duyệt và vào:

```text
http://<PUBLIC-IP-EC2>
```

- Toàn bộ Frontend (`index.html`, `student/`, `teacher/`, `admin/`) được Nginx phục vụ ở cổng `80`.
- Mọi API tự động đi qua `http://<PUBLIC-IP-EC2>/backend/...` → `backend:8080`.
- Webhook SePay (nếu dùng): `http://<PUBLIC-IP-EC2>/api/webhooks/sepay`.

---

## Các lệnh vận hành thường dùng

```bash
# Xem trạng thái các container
docker compose ps

# Xem mức dùng RAM/CPU thực tế
docker stats --no-stream

# Cập nhật code mới từ GitHub
git pull
docker compose up -d --build

# Tắt hệ thống
docker compose down
```

### Mẹo tiết kiệm tối đa Credit
- Khi không cần demo/sử dụng trong nhiều ngày, vào **EC2 Console → Instance state → Stop instance** (chỉ tốn tiền ổ cứng ~\$1.9/tháng thay vì chạy máy 24/7). Lưu ý khi **Start** lại thì Public IPv4 mặc định sẽ đổi sang IP mới — chỉ cần truy cập theo IP mới là web vẫn chạy bình thường (nhờ Frontend tự nhận diện IP).
- Trước khi hết hạn 6 tháng **Free Plan**, nếu không muốn dùng tiếp thì chọn **Terminate instance** và kiểm tra mục **EC2 → Volumes** để chắc chắn không còn ổ cứng thừa.
