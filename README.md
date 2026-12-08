# SmartOrder | Nhà hàng Ẩm thực Bếp Việt

**Hệ thống quản lý đặt bàn và gọi món trực tuyến**

Đồ án học phần **Chuyên đề J2EE** · Khoa Công nghệ Thông tin, Trường Đại học Sài Gòn

Giảng viên hướng dẫn **Thầy Nguyễn Thanh Phước** · Tháng 12 năm 2026

SmartOrder kết nối khách hàng, nhân viên phục vụ, bếp và quản lý trên cùng một hệ thống. Khách có thể đặt bàn trước hoặc mở thực đơn bằng mã QR tại bàn. Khi đơn được gửi, nhân viên tiếp nhận trên màn hình bếp, cập nhật tiến độ và theo dõi trạng thái thanh toán. Quản lý dùng dữ liệu đơn hàng để xem doanh thu và các món bán chạy.

**[Mở SmartOrder trên production](http://129.221.213.52:5173/)**

[Khởi chạy](#khởi-chạy) · [Kịch bản demo](#kịch-bản-demo) · [Kiến trúc hệ thống](#kiến-trúc-hệ-thống) · [Kiểm thử và triển khai](#kiểm-thử-và-triển-khai) · [Tài liệu đồ án](#tài-liệu-đồ-án)

![Màn hình thực đơn tại bàn T01 với các danh mục và giá món](docs/report_assets/ui_screens/hinh_12_user_qr_order.png)

## Chức năng theo vai trò

| Người dùng | Chức năng | Đường dẫn |
| --- | --- | --- |
| Khách vãng lai | Xem thực đơn, tra cứu bàn, mở thực đơn theo mã QR và nhận gợi ý món theo số người, khẩu vị, ngân sách | `/menu`, `/tables`, `/table/T01` |
| Khách hàng · `CUSTOMER` | Đăng ký hoặc đăng nhập, đặt bàn trước, gửi đơn gọi món, thanh toán VNPAY Sandbox, xem lịch sử và tải hóa đơn PDF | `/login`, `/booking`, `/my-orders` |
| Nhân viên · `STAFF` | Tiếp nhận khách, cập nhật sơ đồ bàn, điều phối món trên màn hình bếp (KDS) và xác nhận thu tiền mặt | `/staff/tables`, `/staff/orders` |
| Quản trị viên · `ADMIN` | Quản lý thực đơn, ảnh món, bàn và mã QR, tài khoản, doanh thu và món bán chạy | `/admin/menu`, `/admin/tables`, `/admin/users`, `/admin/stats` |

Trang QR mở công khai. Đăng nhập trước khi gửi đơn từ giỏ hàng vì API tạo đơn yêu cầu JWT.

## Khởi chạy

Nếu chưa có mã nguồn, chạy các lệnh sau trong PowerShell.

```powershell
git clone https://github.com/zaikaman/SmartOrder.git
Set-Location SmartOrder
```

Từ thư mục gốc, tạo `.env` nếu chưa có.

```powershell
if (-not (Test-Path -LiteralPath '.env')) {
    Copy-Item -LiteralPath '.env.example' -Destination '.env'
}
```

### Docker Compose

Cần Docker đang hoạt động và có lệnh `docker compose`. Cách này chạy trọn hệ thống với MySQL, Redis, RabbitMQ và giao diện được phục vụ qua Nginx.

1. Đặt `RABBITMQ_PASSWORD` trong `.env` trước lần khởi động đầu tiên. Có thể tạo mật khẩu bằng lệnh PowerShell `[Guid]::NewGuid().ToString('N') + [Guid]::NewGuid().ToString('N')`.
2. Khởi động và kiểm tra trạng thái các container.

   ```powershell
   docker compose up -d --build
   docker compose ps
   ```

3. Mở [giao diện SmartOrder](http://localhost:5173) sau khi các dịch vụ đã đăng ký với Eureka. Dùng `docker compose logs -f` để xem log và `docker compose down` để dừng hệ thống.

### Chạy mã nguồn trên Windows

Cần **JDK 17** và **Node.js 24** theo cấu hình CI. Dự án có sẵn Maven Wrapper. Khi để trống các cấu hình kết nối cơ sở dữ liệu, ba dịch vụ nghiệp vụ dùng H2 in-memory riêng. Dữ liệu phát sinh trong phiên chạy mất khi dừng dịch vụ. Nếu không chạy Redis, có thể đặt `CACHE_TYPE=none` trong `.env`.

```powershell
npm ci
npm ci --prefix frontend
npm run start
```

`npm run start` nạp `.env`, khởi động năm ứng dụng Spring và Vite. Script khởi động có bước dọn tiến trình đang nghe trên các cổng SmartOrder, vì vậy hãy dừng phiên Docker Compose trước khi chuyển sang cách này. Nhấn `Ctrl+C` để dừng phiên chạy. Muốn kiểm tra đồng bộ bếp và sơ đồ bàn với cách chạy mã nguồn, bật RabbitMQ và `REALTIME_ENABLED` theo [hướng dẫn cấu hình thời gian thực](specs/001-qr-table-ordering/quickstart.md#4-cập-nhật-thời-gian-thực-cho-bếp-và-sơ-đồ-bàn).

Các địa chỉ dùng chung cho hai cách chạy là [giao diện trên cổng 5173](http://localhost:5173), [trạng thái API Gateway](http://localhost:8080/actuator/health) và [bảng đăng ký Eureka](http://localhost:8761). Để quét QR từ điện thoại, đặt `FRONTEND_BASE_URL` thành địa chỉ giao diện mà điện thoại truy cập được rồi sinh lại mã QR.

### Cấu hình tích hợp

| Tích hợp | Biến môi trường |
| --- | --- |
| MySQL hoặc TiDB ngoài Compose | `AUTH_DB_*`, `CATALOG_DB_*`, `BOOKING_DB_*` cho các cấu hình JDBC riêng |
| Tạo quản trị viên | `APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_EMAIL`, `APP_BOOTSTRAP_ADMIN_PASSWORD` |
| Đăng nhập Google | `GOOGLE_CLIENT_ID` ở Auth và `VITE_GOOGLE_CLIENT_ID` khi dựng frontend |
| VNPAY Sandbox | `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_RETURN_URL` |
| Cloudinary | `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` |
| Gmail SMTP | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` |
| Gợi ý món bằng Gemini | `GEMINI_BASE_URL`, `GEMINI_API_KEY`, `GEMINI_MODEL` |
| Frontend triển khai riêng | `VITE_API_GATEWAY_URL` trỏ tới Gateway và kết thúc bằng `/api/v1`. Có thể đặt `VITE_REALTIME_URL` khi WebSocket dùng địa chỉ riêng. |

Xem chú thích của từng biến trong [tệp cấu hình mẫu](.env.example). Với Docker Compose, đối chiếu biến được truyền vào container hoặc lúc dựng frontend trong [cấu hình Compose](docker-compose.yml) và [Dockerfile của frontend](frontend/Dockerfile).

## Kịch bản demo

Đặt `APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_EMAIL` và `APP_BOOTSTRAP_ADMIN_PASSWORD` trong `.env` để tạo quản trị viên đầu tiên. Chọn tên mới và mật khẩu riêng tối thiểu 12 ký tự. Đăng ký tài khoản khách hàng và tài khoản nhân viên qua giao diện. Dùng trang **Quản trị người dùng** để cấp vai trò `STAFF` cho tài khoản nhân viên.

1. **Khách đặt bàn.** Tra bàn theo ngày giờ tại `/tables`, chọn một bàn còn chỗ và đăng nhập để đặt. Có thể chọn món trước.
2. **Nhân viên nhận bàn.** Tìm mã đơn tại `/staff/orders`, xác nhận đơn, rồi chọn **Xác nhận nhận bàn** khi khách đến.
3. **Khách gọi thêm món.** Quét QR của bàn vừa nhận, thêm món và gửi. Hệ thống lưu món vào cùng đơn đang phục vụ.
4. **Bếp và thu ngân.** Chuyển đơn sang **Bắt đầu nấu** và **Đã phục vụ xong**. Khách có thể thanh toán qua VNPAY Sandbox đã cấu hình, hoặc nhân viên thu tiền mặt. Sau đó khách mở hóa đơn tại `/my-orders`.
5. **Quản trị viên.** Chọn khoảng ngày tại `/admin/stats` để xem doanh thu theo thời điểm thanh toán và các món bán chạy.

Bộ dữ liệu đi kèm báo cáo gồm **22 món, 10 bàn, 5 tài khoản và 25 đơn mẫu**. Để có lịch sử đơn phục vụ demo thống kê, dùng [hướng dẫn nạp dữ liệu trình diễn](docs/report-demo-data.md) cho MySQL hoặc TiDB. [Tệp dữ liệu SQL](data.sql) lưu bộ dữ liệu minh họa của đồ án.

Ảnh từ báo cáo gồm [màn hình bếp KDS](docs/report_assets/ui_screens/hinh_06_staff_kds.png), [quản lý bàn và mã QR](docs/report_assets/ui_screens/hinh_05_admin_tables.png) và [thống kê doanh thu](docs/report_assets/ui_screens/hinh_08_admin_stats.png).

## Kiến trúc hệ thống

Frontend React gửi yêu cầu REST và mở kết nối WebSocket qua Spring Cloud Gateway. Gateway tìm địa chỉ dịch vụ qua Netflix Eureka, kiểm tra JWT trên tuyến yêu cầu xác thực, giới hạn tần suất bằng Redis và dùng Resilience4j trên các tuyến REST.

| Thành phần | Cổng mặc định | Trách nhiệm |
| --- | --- | --- |
| [Frontend](frontend/) | `5173` | React 19, TypeScript, Vite, Tailwind CSS |
| [Service Registry](backend/service-registry/) | `8761` | Đăng ký và khám phá dịch vụ với Netflix Eureka |
| [API Gateway](backend/api-gateway/) | `8080` | Cổng vào cho REST và WebSocket, định tuyến và kiểm soát truy cập ở biên |
| [Auth & User](backend/auth-user-service/) | `8081` | Spring Security, JWT, BCrypt, Google Sign-In và quản lý tài khoản |
| [Catalog & Table](backend/catalog-table-service/) | `8082` | Thực đơn với Redis Cache, quản lý bàn, QR bằng ZXing, ảnh Cloudinary và gợi ý món |
| [Booking & Order](backend/booking-order-service/) | `8083` | Đặt bàn, gọi món, vận hành bếp, VNPAY, email, PDF và thống kê |

Ba dịch vụ nghiệp vụ dùng **Java 17, Spring Boot 3.4 và Spring Data JPA**. Theo mô hình **Database per Service**, Auth sở hữu `auth_db` (`users`), Catalog sở hữu `catalog_db` (`menu_items`, `dining_tables`), còn Booking sở hữu `booking_db` (`reservation_orders`, `order_items` và bảng khóa đặt bàn). Booking tham chiếu bàn và món bằng ID, đồng thời lưu đơn giá tại thời điểm gọi món để các lần đổi giá sau đó không làm thay đổi đơn cũ. [Sơ đồ ERD trong báo cáo](docs/report_assets/diagrams/erd_diagram.png).

### Luồng đơn hàng và cập nhật thời gian thực

Khi tiếp nhận yêu cầu đặt bàn, Booking khóa theo bàn trong giao dịch trước khi kiểm tra trùng khung giờ. Khi nhận kết quả VNPAY, dịch vụ đối chiếu chữ ký HMAC-SHA512 và số tiền với đơn hàng. OpenPDF kết xuất hóa đơn từ dữ liệu đơn hàng.

Khi bật cập nhật thời gian thực, Catalog và Booking ghi thay đổi nghiệp vụ cùng bản ghi sự kiện vào một giao dịch. Module [Transactional Outbox](backend/realtime-outbox/) chuyển sự kiện đã lưu sang RabbitMQ và thử lại khi gửi lỗi. Trình duyệt nhận tín hiệu qua STOMP rồi đọc lại dữ liệu qua REST. Kênh cập nhật đơn yêu cầu quyền `STAFF` hoặc `ADMIN`.

```mermaid
sequenceDiagram
    participant C as Khách hàng
    participant G as API Gateway
    participant B as Booking Service
    participant D as Booking DB và Outbox
    participant R as RabbitMQ
    participant K as Màn hình bếp
    C->>G: Gửi đơn
    G->>B: Chuyển yêu cầu tạo đơn
    B->>D: Lưu đơn và sự kiện trong một giao dịch
    D-->>B: Giao dịch hoàn tất
    B-->>G: Trả thông tin đơn
    G-->>C: Xác nhận đã nhận đơn
    B->>R: Gửi sự kiện từ Outbox
    R-->>B: Phát tín hiệu qua STOMP relay
    B-->>G: Chuyển tiếp qua WebSocket
    G-->>K: Thông báo đơn đã thay đổi
    K->>G: Tải lại danh sách đơn qua REST
```

## Kiểm thử và triển khai

| Lệnh | Phạm vi |
| --- | --- |
| `npm run verify` | Chạy kiểm thử Maven cho backend, kiểm tra kiểu TypeScript chạy Vitest và dựng frontend bằng Vite |
| `npm run verify:backend` | Chạy riêng kiểm thử backend |
| `npm --prefix frontend test` | Chạy riêng bộ kiểm thử frontend bằng Vitest |

GitHub Actions kiểm tra thay đổi trên pull request và khi đẩy lên `main`. Khi có lượt đẩy lên `main` vượt qua bước kiểm tra, workflow dùng SSH để cập nhật Docker Compose trên Oracle Cloud VM, sau đó kiểm tra Eureka, Gateway và frontend. [Cấu hình GitHub Actions](.github/workflows/ci-cd.yml).

Phạm vi đồ án là một nhà hàng, với giao diện web và dữ liệu trình diễn. Báo cáo ghi nhận kiểm thử tải lớn và hỗ trợ nhiều chi nhánh là các hạng mục còn mở. Trước khi mở hệ thống ra Internet, cần vô hiệu hóa cơ chế tự tạo lại tài khoản demo và cấu hình khóa JWT riêng cho môi trường triển khai.

## Nhóm thực hiện

| Sinh viên | MSSV | Phụ trách chính |
| --- | --- | --- |
| **Đinh Phúc Thịnh** · Nhóm trưởng | `3122560072` | Đặt bàn, gọi món, KDS, VNPAY, API Gateway, Eureka và Outbox |
| **Trịnh Thế Mạnh** | `3123410211` | Thực đơn, bàn, mã QR, Redis Cache, Cloudinary, Gemini và mô hình dữ liệu |
| **Nguyễn Hoàng Sang** | `3122410356` | Xác thực, quản lý người dùng, hóa đơn PDF, email, thống kê và CI/CD |

Nhóm ghi nhận mức đóng góp đồng đều trong báo cáo đồ án.

## Tài liệu đồ án

- [Báo cáo đồ án SmartOrder (Word)](Bao_cao_SmartOrder.docx)
- [Slide bảo vệ đồ án SmartOrder (PowerPoint)](Bao_cao_SmartOrder.pptx)
- [Kế hoạch kỹ thuật](specs/001-qr-table-ordering/plan.md) và [mô hình dữ liệu](specs/001-qr-table-ordering/data-model.md)
- [Đặc tả REST API giai đoạn thiết kế](specs/001-qr-table-ordering/contracts/rest-api.md) và [hướng dẫn cấu hình mở rộng](specs/001-qr-table-ordering/quickstart.md)
