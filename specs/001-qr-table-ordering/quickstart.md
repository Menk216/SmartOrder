# Hướng Dẫn Khởi Chạy Nhanh, Tích Hợp API & Deploy (Phase 1 Quickstart)

**Tính năng**: Hệ Thống Quản Lý Đặt Bàn và Gọi Món Trực Tuyến - Nhà Hàng Ẩm Thực Bếp Việt (`001-qr-table-ordering`)  
**Ngày tạo**: 2026-10-13

---

## 1. Tổng Quan Cổng Dịch Vụ (Ports Mapping)

| Thành phần | Thư mục | Cổng mặc định | Chức năng chính |
|---|---|---|---|
| **Registry: `service-registry`** | `backend/service-registry` | `8761` | Netflix Eureka Server quản lý đăng ký và khám phá dịch vụ động |
| **Gateway: `api-gateway`** | `backend/api-gateway` | `8080` | Cổng vào duy nhất, định tuyến `lb://`, Edge JWT Auth, Redis Rate Limit, Resilience4j CB |
| **Service 1: `auth-user-service`** | `backend/auth-user-service` | `8081` | Đăng ký, đăng nhập JWT/OAuth2, phân quyền `CUSTOMER`, `STAFF`, `ADMIN` |
| **Service 2: `catalog-table-service`** | `backend/catalog-table-service` | `8082` | Quản lý thực đơn (Redis Cache), Cloudinary, bàn ăn, mã QR, AI Gemini, `TablesPublisher` |
| **Service 3: `booking-order-service`** | `backend/booking-order-service` | `8083` | Đặt bàn chống trùng, gọi Catalog qua `@LoadBalanced` + Resilience4j CB, VNPAY, PDF, KDS STOMP |
| **Frontend: React + Vite** | `frontend` | `5173` | Giao diện SPA kết nối duy nhất tới `api-gateway` (`:8080`) |

---

## 2. Cấu Hình Biến Môi Trường (Tích Hợp API & Database)

Hệ thống hỗ trợ chạy ngay lập tức ở chế độ phát triển cục bộ với các giá trị mặc định an toàn, đồng thời cho phép cấu hình biến môi trường thực tế cho **Aiven MySQL**, **VNPAY Sandbox**, **JavaMailSender (Gmail/SendGrid)** và **Cloudinary**:

```powershell
# 1. Database per Service (Mặc định dùng H2 tách riêng auth_db/catalog_db/booking_db;
# hoặc điền riêng AUTH_DB_*, CATALOG_DB_*, BOOKING_DB_* cho MySQL/TiDB Cloud)
$env:AUTH_DB_URL="jdbc:mysql://localhost:3306/auth_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
$env:CATALOG_DB_URL="jdbc:mysql://localhost:3306/catalog_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
$env:BOOKING_DB_URL="jdbc:mysql://localhost:3306/booking_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_DRIVER="com.mysql.cj.jdbc.Driver"
$env:DB_USERNAME="root"
$env:DB_PASSWORD=""

# 2. JWT Secret dùng chung cho cả 3 Microservices
$env:JWT_SECRET="DoAnJ2EE_SuperSecretKey_For_Jwt_Authentication_2026_ Minimum32Bytes"

# 3. VNPAY Sandbox (Service 3 - Port 8083)
$env:VNPAY_TMN_CODE="DEMOV210"
$env:VNPAY_HASH_SECRET="RAOEXHYVSDDIIENYWSLDIIZTANXUXZFJ"
$env:VNPAY_PAY_URL="https://sandbox.vnpayment.vn/paymentv2/vpcpay.html"
$env:VNPAY_RETURN_URL="http://localhost:5173/payment/vnpay-return"

# 4. Email Gmail SMTP (App Password) (Service 3 - Port 8083)
$env:MAIL_HOST="smtp.gmail.com"
$env:MAIL_PORT="587"
$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="your-app-password"

# 5. Cloudinary Lưu trữ ảnh món ăn (Service 2 - Port 8082)
$env:CLOUDINARY_CLOUD_NAME="demo"
$env:CLOUDINARY_API_KEY=""
$env:CLOUDINARY_API_SECRET=""
```

---

## 3. Khởi Chạy Nhanh Toàn Bộ Hệ Thống Trong 1 Terminal

Tại thư mục gốc dự án `d:\DoAnJ2EE`:

```powershell
npm run start
```

Lệnh này sẽ tự động khởi chạy đồng thời cả 4 thành phần trong cùng 1 cửa sổ terminal với màu sắc phân biệt trực quan:
- **`[AUTH:8081]`**: Auth & User Microservice (`http://localhost:8081`)
- **`[CATALOG:8082]`**: Catalog & Table Microservice (`http://localhost:8082`)
- **`[BOOKING:8083]`**: Booking & Order Microservice (`http://localhost:8083`)
- **`[FRONTEND:5173]`**: Giao diện React Vite (`http://localhost:5173`)

*(Nhấn `Ctrl + C` để dừng đồng thời toàn bộ các services).*

### Các Lệnh Khởi Chạy Tùy Chọn Khác:

```powershell
# Chỉ chạy 3 microservices backend trong 1 terminal:
npm run start:backend

# Chỉ chạy giao diện frontend:
npm run start:frontend
```

### Bước 2: Chạy Frontend (React + Vite)
Từ thư mục `d:\DoAnJ2EE\frontend`:

```powershell
npm install
npm run dev
```

Truy cập ứng dụng tại `http://localhost:5173`.

---

## 4. Cập nhật thời gian thực cho Bếp và Sơ đồ bàn

Docker Compose chạy RabbitMQ cùng ứng dụng. Đặt `RABBITMQ_PASSWORD` trong tệp `.env` trước lần khởi động đầu tiên. Có thể tạo giá trị ngẫu nhiên trong PowerShell bằng `[Guid]::NewGuid().ToString('N') + [Guid]::NewGuid().ToString('N')`. Tài khoản mặc định của Compose là `smartorder` và có thể đổi qua `RABBITMQ_USER`. Giữ thông tin đăng nhập nhất quán với dữ liệu RabbitMQ đã khởi tạo.

```powershell
docker compose up -d --build
```

Để chỉ dùng Docker cho RabbitMQ và tiếp tục chạy ứng dụng bằng `npm run start`, khởi động bằng `docker compose up -d --wait rabbitmq` rồi đặt các biến sau trong `.env`.

| Biến | Giá trị khi chạy cục bộ |
|---|---|
| `REALTIME_ENABLED` | `true` cho Catalog và Booking |
| `SPRING_RABBITMQ_HOST` | `localhost` |
| `SPRING_RABBITMQ_USERNAME` | Giá trị `RABBITMQ_USER` của Compose, mặc định là `smartorder` |
| `SPRING_RABBITMQ_PASSWORD` | Cùng giá trị với `RABBITMQ_PASSWORD` |
| `RABBITMQ_STOMP_PORT` | `61613` cho Booking |
| `REALTIME_ALLOWED_ORIGINS` | Danh sách origin frontend phân cách bằng dấu phẩy. Mặc định gồm cổng 5173 trên `localhost` và `127.0.0.1`. |

Với môi trường triển khai riêng, bật plugin `rabbitmq_stomp` và cho Catalog, Booking truy cập cùng virtual host RabbitMQ qua AMQP. Booking cũng cần kết nối đến cổng STOMP. Có thể cấu hình tên máy chủ riêng qua `RABBITMQ_STOMP_HOST` và bật xác minh TLS bằng `RABBITMQ_STOMP_SSL=true` khi dùng cổng STOMP TLS. Nếu frontend ở tên miền khác, đặt origin thực tế trong `REALTIME_ALLOWED_ORIGINS` và cấu hình `VITE_REALTIME_URL` trỏ đến `wss://<booking-host>/api/v1/realtime` khi dựng frontend. Khi `VITE_ORDER_API_URL` đã trỏ đúng Booking API, frontend tự suy ra đường dẫn WebSocket từ URL đó. Chỉ công khai endpoint WebSocket của Booking.

Khi dùng CloudAMQP trên Heroku, gắn cùng một add-on RabbitMQ vào Catalog và Booking để cả hai dịch vụ nhận `CLOUDAMQP_URL`. Đặt `RABBITMQ_STOMP_SSL=true` và `RABBITMQ_STOMP_PORT=61614` ở Booking.

Booking dùng JWT nội bộ có thời hạn 2 phút để cập nhật trạng thái bàn qua Catalog. Khi triển khai, dùng một `JWT_SECRET` ngẫu nhiên cho cả ba dịch vụ và đặt thêm một `INTERNAL_JWT_SECRET` riêng cho Catalog và Booking. Mỗi khóa phải có tối thiểu 32 byte. Khi phát triển cục bộ, hai loại JWT có thể dùng chung khóa `JWT_SECRET`.

Khi bật `REALTIME_ENABLED`, Booking và Catalog ghi thông báo vào bảng `realtime_outbox` trong cùng giao dịch với thay đổi nghiệp vụ. Mỗi dịch vụ khởi tạo bảng và chỉ mục trong cơ sở dữ liệu riêng khi khởi động. Dùng MySQL hoặc TiDB với dữ liệu bền vững khi triển khai. Nếu môi trường đặt `spring.sql.init.mode=never`, áp dụng [tệp tạo bảng](../../backend/realtime-outbox/src/main/resources/realtime-outbox-schema.sql) vào cả hai cơ sở dữ liệu trước khi khởi động phiên bản mới.

Tiến trình gửi đọc các bản ghi đã commit, giữ chỗ có thời hạn và xóa bản ghi sau khi RabbitMQ xác nhận. Bản ghi được lấy lại khi tiến trình ngừng giữa chừng và thời hạn giữ chỗ kết thúc. Sự cố sau khi RabbitMQ xác nhận có thể dẫn đến gửi lại cùng ID. Khi gửi lỗi, thời gian chờ bắt đầu từ 2 giây, tăng gấp đôi và tối đa 5 phút. Sau 12 lỗi, sự kiện chuyển sang trạng thái `DEAD` và được giữ lại để xử lý. Các giá trị có thể cấu hình qua `realtime.outbox.max-attempts`, `realtime.outbox.initial-retry-delay`, `realtime.outbox.max-retry-delay`, `realtime.outbox.confirm-timeout`, `realtime.outbox.lease-duration`, `realtime.outbox.batch-size` và `realtime.outbox.poll-interval` trong cấu hình Spring Boot.

Kênh `/topic/smartorder.tables.changed` dùng mã đăng ký `tables` và phục vụ cả sơ đồ công khai. Kênh `/topic/smartorder.orders.changed` dùng mã đăng ký `orders` và chỉ cho `STAFF` và `ADMIN` có JWT hợp lệ trong header `Authorization` của STOMP `CONNECT`. Xác nhận của RabbitMQ kết thúc việc gửi tới exchange. Trình duyệt đang đăng ký dùng thông báo `changed` để đọc lại dữ liệu qua REST, nên tín hiệu trùng vẫn an toàn. Khi không có trình duyệt đăng ký, RabbitMQ vẫn có thể xác nhận sự kiện tại exchange. Khi mất WebSocket, màn hình đang hiển thị đọc lại dữ liệu mỗi 15 giây và đồng bộ ngay khi đăng ký lại thành công. Khi kết nối ổn định, màn hình đối chiếu với REST mỗi phút.

### Tra cứu và phát lại sự kiện lỗi

Truy vấn trong cơ sở dữ liệu Booking đối với thông báo đơn món hoặc trong cơ sở dữ liệu Catalog đối với thông báo sơ đồ bàn. Các cột thời gian dùng mili giây Unix UTC.

```sql
SELECT id, routing_key, failures, created_at, failed_at, last_error
FROM realtime_outbox
WHERE status = 'DEAD'
ORDER BY failed_at, id;
```

Sau khi khắc phục lỗi broker hoặc kết nối, đặt `@outbox_id` thành ID lấy từ truy vấn trên và chạy lệnh sau. Tiến trình gửi sẽ lấy lại bản ghi với cùng ID và bộ đếm gửi lỗi mới.

```sql
UPDATE realtime_outbox
SET status = 'PENDING', available_at = 0, failures = 0,
    claim_token = NULL, failed_at = NULL, last_error = NULL
WHERE id = @outbox_id AND status = 'DEAD';
```

---

## 5. Tài Khoản Mẫu Khởi Tạo Sẵn (Seeded Accounts)

| Nhóm người dùng | Vai trò | Username | Password | Mô tả quyền hạn |
|---|---|---|---|---|
| **Anonymous** | Không cần đăng nhập | - | - | Xem thực đơn, tra cứu bàn trống, quét mã QR tại bàn xem món |
| **Logged-in User** | `CUSTOMER` | `customer` | `Customer@123` | Đặt bàn trước, chọn món gửi order, xem lịch sử cá nhân, thanh toán VNPAY, tải PDF |
| **Staff** | `STAFF` | `staff` | `Staff@123` | Quản lý sơ đồ bàn, xác nhận đơn đặt bàn, cập nhật trạng thái món (`Đang nấu` -> `Đã phục vụ`) |
| **Admin** | `ADMIN` | `admin` | `Admin@123` | Toàn quyền CRUD thực đơn (tải ảnh), CRUD bàn & mã QR, quản lý tài khoản, thống kê doanh thu |

---

## 6. Lệnh Kiểm Tra Chất Lượng Toàn Dự Án (`npm run verify`)

Từ thư mục gốc `d:\DoAnJ2EE`:

```powershell
npm run verify
```

Lệnh này tự động chạy kiểm thử đơn vị & tích hợp trên cả 3 Microservices (`auth-user-service`, `catalog-table-service`, `booking-order-service`) và kiểm tra TypeScript, ESLint, Vitest cùng bản dựng Production của `frontend`.

---

## 7. Hướng Dẫn Deploy Cloud (Oracle Cloud VM + TiDB Cloud + Vercel)

1. **Database (TiDB Cloud Serverless - Database per Service)**:
   - Tạo 3 cụm TiDB Cloud Serverless độc lập (`auth_db`, `catalog_db`, `booking_db`), lấy chuỗi kết nối JDBC SSL điền vào `AUTH_DB_*`, `CATALOG_DB_*`, `BOOKING_DB_*` trong `.env`.
2. **Backend (Oracle Cloud VM + Docker Compose + CI/CD)**:
   - Triển khai đồng bộ 9 container (`service-registry :8761`, `api-gateway :8080`, 3 microservice nghiệp vụ, `mysql`, `redis`, `rabbitmq`, `frontend`) lên **Oracle Cloud VM** qua `.github/workflows/ci-cd.yml` (tự động `rsync` và `docker compose up -d --build --remove-orphans`).
   - Sau khi khởi động, pipeline tự kiểm tra đủ 4 service trên Eureka `:8761/eureka/apps` và `/actuator/health` trên Gateway `:8080`.
3. **Frontend (Vercel)**:
   - Kết nối thư mục `frontend/` lên Vercel, cấu hình `VITE_API_GATEWAY_URL` trỏ về URL `api-gateway` trên Oracle Cloud VM.
