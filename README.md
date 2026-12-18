# HealthManagement — Hệ thống Quản lý Sức khỏe & Đề xuất Dinh dưỡng Cá nhân hóa

**HealthManagement** là ứng dụng web theo dõi thể trạng, phân tích chỉ số sức khỏe và đề xuất thực đơn cá nhân hóa theo kiến trúc **Microservices**. Hệ thống kết hợp **Spring Boot / Spring Cloud** ở Backend, **React + TypeScript** ở Frontend và một **dịch vụ Machine Learning (FastAPI)** để dự đoán phần trăm mỡ cơ thể (PBF — *Percentage Body Fat*).

---

## 1. Các Repository trong hệ thống

| Thành phần | Công nghệ | Repository |
|---|---|---|
| **Backend** (repo hiện tại) | Java 21, Spring Boot 3.2.3, Spring Cloud 2023.0.0 | [DevWithMe0408/HealthManagement](https://github.com/DevWithMe0408/HealthManagement) |
| **Frontend** | React 19, TypeScript, Vite 6, Tailwind CSS 4 | [DevWithMe0408/Health-management-frontend](https://github.com/DevWithMe0408/Health-management-frontend) |
| **AI / ML Service** | Python 3.14, FastAPI, scikit-learn 1.8.0, XGBoost 3.2.0 | [DevWithMe0408/TichHopML](https://github.com/DevWithMe0408/TichHopML) |

---

## 2. Giới thiệu & Tính năng chính

### Phân hệ Người dùng (User)
- **Xác thực & Onboarding:** Đăng ký, đăng nhập bằng JWT (Access Token & Refresh Token), quy trình Onboarding hướng dẫn nhập thông tin ban đầu.
- **Theo dõi & Phân tích chỉ số cơ thể:** Nhập số đo nhân trắc học (chiều cao, cân nặng, vòng cổ, ngực, bụng, hông, đùi...), tự động tính **BMI, BMR, TDEE** và dự đoán **PBF** thông qua dịch vụ ML.
- **Phân loại thể trạng & Lộ trình mục tiêu:** Tự động đánh giá thể trạng (`GAY`, `CAN_DOI`, `THUA_CAN`, `BEO_PHI`), gợi ý mục tiêu (`TANG`, `DUY_TRI`, `GIAM`) và thiết lập mục tiêu cân nặng theo lộ trình.
- **Đề xuất thực đơn thông minh:** Tạo thực đơn theo ngày dựa trên nhu cầu năng lượng (macro), sở thích, dị ứng, món ghim/đổi món linh hoạt và xem **chi tiết thành phần nguyên liệu** của từng món ăn.
- **Nhật ký dinh dưỡng & Thống kê:** Ghi nhận lịch sử ăn uống, theo dõi mức độ tuân thủ mục tiêu và biểu đồ xu hướng chỉ số theo ngày/tuần/tháng.

### Phân hệ Quản trị (Admin)
- **Dashboard tổng quan:** Thống kê người dùng, dữ liệu dinh dưỡng và độ phủ món ăn theo bữa.
- **Quản lý danh mục món ăn & người dùng:** Thêm/sửa/xóa món ăn, xem chi tiết hồ sơ và lịch sử người dùng.
- **Cấu hình hệ thống đề xuất:** Điều chỉnh trọng số chấm điểm, mức phạt (penalty), cấu hình bữa ăn và mục tiêu dinh dưỡng.

---

## 3. Kiến trúc tổng quan & Cổng kết nối

| Thành phần | Cổng (Port) | Vai trò |
|---|---|---|
| `discovery-server` | `8761` | Eureka Service Registry — **khởi động đầu tiên** |
| `api-gateway` | `8080` | Cổng vào duy nhất định tuyến & xác thực JWT cho toàn bộ API |
| `user-service` | `8081` | Quản lý tài khoản, JWT, hồ sơ, mục tiêu & tùy chọn (`user_db`) |
| `health-data-service` | `8085` | Quản lý chỉ số sức khỏe, tính toán thể trạng & gọi ML Service (`health_db`) |
| `nutrition-service` | `8888` | Danh mục món ăn, nguyên liệu, engine đề xuất thực đơn & nhật ký ăn (`nutrition_db`) |
| `ml-service` (`TichHopML`) | `8000` | API FastAPI dự đoán PBF tại `POST /v1/predict/pbf` và `GET /health` |
| `frontend` | `5173` | Giao diện người dùng React + Vite |
| MySQL (Docker) | `3306` | Cơ sở dữ liệu cho các service |
| RabbitMQ (Docker) | `5672` / `15672` | Message broker đồng bộ sự kiện người dùng (`user.events.exchange`) |

**Thứ tự khởi động chuẩn:**
`Docker (MySQL + RabbitMQ)` → `Tạo DB & User` → `ML Service (8000)` → `discovery-server (8761)` → `user-service / health-data-service / nutrition-service` → `api-gateway (8080)` → `Frontend (5173)`.

---

## 4. Yêu cầu môi trường (Prerequisites)

- **Docker Desktop** (đã cài sẵn Docker Compose và đang chạy)
- **JDK 21** (Maven Wrapper `mvnw` / `mvnw.cmd` đã có sẵn trong repo, không cần cài Maven rời)
- **Node.js 20 LTS** trở lên (kèm `npm`)
- **Python 3.14** *(khuyến nghị đúng phiên bản 3.14 vì `TichHopML/requirements.txt` ghim `numpy==2.4.4`, `pandas==3.0.2`, `scikit-learn==1.8.0`, `xgboost==3.2.0`)*

---

## 5. Hướng dẫn cài đặt và chạy hệ thống

### Bước 1: Clone các repository
```bash
git clone https://github.com/DevWithMe0408/HealthManagement.git
git clone https://github.com/DevWithMe0408/Health-management-frontend.git
git clone https://github.com/DevWithMe0408/TichHopML.git
```

### Bước 2: Khởi động hạ tầng (MySQL + RabbitMQ)
Tại thư mục gốc của repo Backend (`HealthManagement`):
```bash
cd HealthManagement
docker compose up -d
```
Kiểm tra container đang chạy:
```bash
docker ps
```
Đảm bảo thấy `mysql_container` và `rabbitmq_container` ở trạng thái `Up`.
- Giao diện quản lý RabbitMQ: `http://localhost:15672` (mặc định `guest` / `guest`).

### Bước 3: Khởi tạo Database & User trong MySQL
Các service kết nối tới 3 database riêng (`user_db`, `health_db`, `nutrition_db`). Bạn cần tạo đủ 3 database và cấp quyền cho các user tương ứng theo cấu hình `application.yml`:

```sql
CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS health_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS nutrition_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'userdb_user'@'%' IDENTIFIED BY 'userdb_password';
GRANT ALL PRIVILEGES ON user_db.* TO 'userdb_user'@'%';

CREATE USER IF NOT EXISTS 'health_user'@'%' IDENTIFIED BY 'health_password';
GRANT ALL PRIVILEGES ON health_db.* TO 'health_user'@'%';

CREATE USER IF NOT EXISTS 'nutrition_user'@'%' IDENTIFIED BY 'nutrition_password';
GRANT ALL PRIVILEGES ON nutrition_db.* TO 'nutrition_user'@'%';

FLUSH PRIVILEGES;
```
Có thể chạy nhanh qua Docker:
```bash
docker exec -i mysql_container mysql -uroot -prootpassword -e "CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE DATABASE IF NOT EXISTS health_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE DATABASE IF NOT EXISTS nutrition_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE USER IF NOT EXISTS 'userdb_user'@'%' IDENTIFIED BY 'userdb_password'; GRANT ALL PRIVILEGES ON user_db.* TO 'userdb_user'@'%'; CREATE USER IF NOT EXISTS 'health_user'@'%' IDENTIFIED BY 'health_password'; GRANT ALL PRIVILEGES ON health_db.* TO 'health_user'@'%'; CREATE USER IF NOT EXISTS 'nutrition_user'@'%' IDENTIFIED BY 'nutrition_password'; GRANT ALL PRIVILEGES ON nutrition_db.* TO 'nutrition_user'@'%'; FLUSH PRIVILEGES;"
```
> **Lưu ý:** Khi `spring.jpa.hibernate.ddl-auto: update` chạy, bảng sẽ được tự động tạo. Nếu có file dump/seed dữ liệu (ví dụ `nutrition-service/src/main/resources/db/dish_seed.sql` hoặc `health-data-service/src/main/resources/db/model1_pbf_migration.sql`), hãy import bổ sung nếu cần dữ liệu mẫu đầy đủ.

### Bước 4: Cài đặt và chạy AI / ML Service (`TichHopML`)
Mở terminal tại thư mục `TichHopML`:

**Windows (PowerShell):**
```powershell
cd TichHopML
py -3.14 -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

**macOS / Linux:**
```bash
cd TichHopML
python3.14 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```
Kiểm tra dịch vụ ML hoạt động tại: `http://localhost:8000/health` (trả về `{"status":"ok", ...}`).

### Bước 5: Build và chạy Backend (`HealthManagement`)

#### 5.1. Build toàn bộ project & cài module `common`
Tại thư mục gốc `HealthManagement`:
```powershell
# Windows
.\mvnw.cmd clean install -DskipTests
```
```bash
# macOS / Linux
./mvnw clean install -DskipTests
```

#### 5.2. Chạy các microservice theo thứ tự
Mở **5 cửa sổ terminal riêng** tại các thư mục con của `HealthManagement` (trên macOS/Linux thay `.\mvnw.cmd` bằng `./mvnw`):

1. **`discovery-server`** (chờ khởi động xong, kiểm tra `http://localhost:8761`):
   ```powershell
   cd discovery-server
   ..\mvnw.cmd spring-boot:run
   ```
2. **`user-service`**:
   ```powershell
   cd user-service
   ..\mvnw.cmd spring-boot:run
   ```
3. **`health-data-service`**:
   ```powershell
   cd health-data-service
   ..\mvnw.cmd spring-boot:run
   ```
4. **`nutrition-service`**:
   ```powershell
   cd nutrition-service
   ..\mvnw.cmd spring-boot:run
   ```
5. **`api-gateway`** (chạy sau cùng):
   ```powershell
   cd api-gateway
   ..\mvnw.cmd spring-boot:run
   ```

Sau khi khởi động xong, kiểm tra `http://localhost:8761` để xác nhận 4 service (`API-GATEWAY`, `USER-SERVICE`, `HEALTH-DATA-SERVICE`, `NUTRITION-SERVICE`) đã đăng ký thành công với Eureka.

### Bước 6: Cài đặt và chạy Frontend (`Health-management-frontend`)
Mở terminal tại thư mục `Health-management-frontend`:
```bash
cd Health-management-frontend
npm install
```
Kiểm tra file `.env` ở thư mục gốc Frontend (mặc định đã trỏ về API Gateway cổng `8080`):
```env
VITE_API_BASE_URL=http://localhost:8080/api/auth
VITE_API_GW_BASE_URL=http://localhost:8080
```
Khởi chạy giao diện:
```bash
npm run dev
```
Truy cập ứng dụng trên trình duyệt tại địa chỉ Vite hiển thị (mặc định: `http://localhost:5173`).
