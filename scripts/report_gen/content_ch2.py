import os
import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from report_gen.styles import (
    add_heading_1, add_heading_2, add_heading_3,
    add_body_p, add_bullet_p, add_caption_table, add_caption_figure,
    add_table_data
)

def add_picture_with_caption(doc, img_path, caption_text, width=Inches(5.8)):
    if os.path.exists(img_path):
        p_img = doc.add_paragraph()
        p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_img.paragraph_format.space_before = Pt(8)
        p_img.paragraph_format.space_after = Pt(2)
        r = p_img.add_run()
        r.add_picture(img_path, width=width)
    else:
        p_img = doc.add_paragraph()
        p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_img.paragraph_format.space_before = Pt(8)
        p_img.paragraph_format.space_after = Pt(2)
        r = p_img.add_run(f"[Hình ảnh chưa có tại: {img_path}]")
        r.italic = True
    add_caption_figure(doc, caption_text)

def build_chapter_2(doc):
    # =========================================================================
    # CHƯƠNG 2: THIẾT KẾ
    # =========================================================================
    add_heading_1(doc, "CHƯƠNG 2: THIẾT KẾ", "ch2")

    add_body_p(doc, "Thiết kế hệ thống phần mềm đóng vai trò cốt lõi trong việc đảm bảo tính ổn định, hiệu năng mở rộng và khả năng bảo trì lâu dài của ứng dụng doanh nghiệp. Chương này tập trung trình bày chi tiết ba khía cạnh thiết kế trọng tâm của đồ án: thiết kế cơ sở dữ liệu quan hệ (ERD và từ điển dữ liệu chuẩn hóa), thiết kế kiến trúc phân tầng Microservices Backend & Frontend SPA, và thiết kế hệ thống giao diện trải nghiệm người dùng hoàn chỉnh cho toàn bộ các phân hệ.")

    # -------------------------------------------------------------------------
    # 2.1 CƠ SỞ DỮ LIỆU
    # -------------------------------------------------------------------------
    add_heading_2(doc, "2.1 CƠ SỞ DỮ LIỆU", "ch2_1")
    add_body_p(doc, "Hệ thống SmartOrder áp dụng triệt để mẫu hình Database per Service: 5 thực thể cốt lõi (cùng bảng khóa TableReservationLock và bảng kỹ thuật realtime_outbox phục vụ Transactional Outbox tại catalog_db, booking_db) được phân tách hoàn toàn vào 3 cơ sở dữ liệu độc lập theo từng Microservice (auth_db cho Auth Service, catalog_db cho Catalog Service và booking_db cho Booking Service). Các dịch vụ tuyệt đối không truy cập chéo hoặc join SQL trực tiếp giữa các cơ sở dữ liệu mà trao đổi dữ liệu thông qua REST API liên dịch vụ (@LoadBalanced RestClient định danh qua Eureka Service Registry kèm JWT nội bộ 2 phút và Resilience4j Circuit Breaker).")

    # 2.1.1 Mô hình quan hệ thực thể (ERD)
    add_heading_3(doc, "2.1.1 Mô hình quan hệ thực thể (ERD)", "ch2_1_1")
    add_body_p(doc, "Sơ đồ quan hệ thực thể (ERD) dưới đây minh họa ranh giới phân tách dữ liệu vào 3 cơ sở dữ liệu độc lập: auth_db (bảng USERS), catalog_db (bảng DINING_TABLES, MENU_ITEMS) và booking_db (bảng RESERVATION_ORDERS, ORDER_ITEMS). Các đường nét đứt giữa 3 DB chỉ là tham chiếu định danh logic theo ID qua API, còn mối quan hệ vật lý 1-N kết hợp ràng buộc Cascade Delete giữa RESERVATION_ORDERS và ORDER_ITEMS nằm trọn vẹn bên trong booking_db.")

    # Chèn Hình 1: ERD
    add_picture_with_caption(doc, "docs/report_assets/diagrams/erd_diagram.png",
                             "Hình 1: Sơ đồ quan hệ thực thể (ERD) hệ thống SmartOrder", width=Inches(6.2))

    # 2.1.2 Từ điển dữ liệu chi tiết các bảng
    add_heading_3(doc, "2.1.2 Từ điển dữ liệu chi tiết các bảng", "ch2_1_2")
    add_body_p(doc, "Dưới đây là đặc tả chi tiết cấu trúc các bảng trong cơ sở dữ liệu của hệ thống, bao gồm tên trường, kiểu dữ liệu, các ràng buộc toàn vẹn và ý nghĩa nghiệp vụ cụ thể:")

    # Bảng 2.1: USERS
    add_caption_table(doc, "Bảng 2.1: Từ điển dữ liệu bảng users (auth-user-service)")
    tbl_users_headers = ["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả nghiệp vụ"]
    tbl_users_data = [
        ["id", "BIGINT", "PK, Auto Increment", "Định danh duy nhất của người dùng"],
        ["username", "VARCHAR(60)", "UNIQUE, NOT NULL", "Tên tài khoản dùng để đăng nhập hệ thống"],
        ["password", "VARCHAR(255)", "NOT NULL", "Mật khẩu người dùng đã băm bảo mật một chiều bằng BCrypt"],
        ["email", "VARCHAR(120)", "UNIQUE, NOT NULL", "Địa chỉ email liên hệ, nhận thông báo hóa đơn và OTP"],
        ["full_name", "VARCHAR(120)", "NOT NULL", "Họ và tên đầy đủ của khách hàng hoặc nhân viên"],
        ["phone", "VARCHAR(20)", "NULLABLE", "Số điện thoại di động liên hệ khi nhận bàn"],
        ["role", "VARCHAR(20)", "NOT NULL", "Vai trò người dùng trong hệ thống (CUSTOMER, STAFF, ADMIN)"],
        ["auth_provider", "VARCHAR(20)", "NOT NULL", "Nguồn xác thực tài khoản: 'LOCAL' hoặc 'GOOGLE'"],
        ["avatar_url", "VARCHAR(255)", "NULLABLE", "Đường dẫn ảnh đại diện của người dùng"],
        ["active", "BOOLEAN", "NOT NULL, Default TRUE", "Trạng thái hoạt động của tài khoản (TRUE: đang hoạt động)"],
        ["created_at", "TIMESTAMP", "NOT NULL", "Thời điểm tạo tài khoản"]
    ]
    add_table_data(doc, tbl_users_headers, tbl_users_data, [Cm(2.8), Cm(2.8), Cm(3.8), Cm(6.6)])

    # Bảng 2.2: DINING_TABLES
    add_caption_table(doc, "Bảng 2.2: Từ điển dữ liệu bảng dining_tables (catalog-table-service)")
    tbl_tables_headers = ["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả nghiệp vụ"]
    tbl_tables_data = [
        ["id", "BIGINT", "PK, Auto Increment", "Định danh duy nhất của bàn ăn"],
        ["table_number", "VARCHAR(30)", "UNIQUE, NOT NULL", "Số hiệu bàn định danh (Ví dụ: T01, T02, VIP-01)"],
        ["capacity", "INT", "NOT NULL", "Sức chứa số lượng khách tối đa tại bàn (2, 4, 6, 8, 12 chỗ)"],
        ["area", "VARCHAR(50)", "NOT NULL", "Khu vực phân bổ mặt bằng (Tầng 1, Tầng 2, Phòng VIP, Sân vườn)"],
        ["status", "VARCHAR(20)", "NOT NULL", "Trạng thái phục vụ (AVAILABLE: Trống, RESERVED: Đã đặt, OCCUPIED: Đang ăn)"],
        ["qr_code_url", "VARCHAR(255)", "NULLABLE", "Đường dẫn tải tệp ảnh mã QR động do hệ thống sinh"],
        ["active", "BOOLEAN", "NOT NULL, Default TRUE", "Trạng thái hoạt động của bàn ăn"],
        ["created_at", "TIMESTAMP", "NOT NULL", "Thời điểm khởi tạo bàn ăn"]
    ]
    add_table_data(doc, tbl_tables_headers, tbl_tables_data, [Cm(2.8), Cm(2.8), Cm(3.8), Cm(6.6)])

    # Bảng 2.3: MENU_ITEMS
    add_caption_table(doc, "Bảng 2.3: Từ điển dữ liệu bảng menu_items (catalog-table-service)")
    tbl_menu_headers = ["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả nghiệp vụ"]
    tbl_menu_data = [
        ["id", "BIGINT", "PK, Auto Increment", "Định danh duy nhất của món ăn"],
        ["name", "VARCHAR(120)", "NOT NULL", "Tên món ăn ẩm thực Việt Nam (Ví dụ: Cơm niêu cá kho tộ)"],
        ["price", "DECIMAL(12,2)", "NOT NULL", "Đơn giá niêm yết của món ăn (VNĐ)"],
        ["description", "TEXT", "NULLABLE", "Mô tả nguyên liệu, hương vị đặc trưng và quy cách phục vụ"],
        ["category", "VARCHAR(50)", "NOT NULL", "Danh mục món ăn: KHAI_VI, MON_CHINH, LAU_CANH, RAU_XAO, TRANG_MIENG"],
        ["image_url", "VARCHAR(255)", "NULLABLE", "Đường dẫn ảnh món ăn lưu trữ trên đám mây Cloudinary CDN"],
        ["status", "VARCHAR(20)", "NOT NULL", "Trạng thái kinh doanh (AVAILABLE: Sẵn sàng, OUT_OF_STOCK: Tạm hết, INACTIVE: Ngừng bán)"],
        ["created_at", "TIMESTAMP", "NOT NULL", "Thời điểm thêm món vào thực đơn"]
    ]
    add_table_data(doc, tbl_menu_headers, tbl_menu_data, [Cm(2.8), Cm(2.8), Cm(3.8), Cm(6.6)])

    # Bảng 2.4: RESERVATION_ORDERS
    add_caption_table(doc, "Bảng 2.4: Từ điển dữ liệu bảng reservation_orders (booking-order-service)")
    tbl_orders_headers = ["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả nghiệp vụ"]
    tbl_orders_data = [
        ["id", "BIGINT", "PK, Auto Increment", "Định danh duy nhất của đơn đặt bàn / gọi món"],
        ["order_code", "VARCHAR(50)", "UNIQUE, NOT NULL", "Mã đơn hàng định danh thương mại (Ví dụ: ORD-20261124-XXXX)"],
        ["user_id", "BIGINT", "NULLABLE", "Khóa ngoại tham chiếu người dùng (NULL nếu khách vãng lai quét QR)"],
        ["table_id", "BIGINT", "NOT NULL", "Khóa ngoại tham chiếu bàn ăn phục vụ"],
        ["table_number", "VARCHAR(30)", "NOT NULL", "Số hiệu bàn lưu vết trực tiếp phục vụ hiển thị nhanh"],
        ["reservation_time", "TIMESTAMP", "NOT NULL", "Thời điểm khách hẹn đến dùng bữa"],
        ["party_size", "INT", "NOT NULL", "Số lượng thực khách dự kiến"],
        ["total_amount", "DECIMAL(12,2)", "NOT NULL", "Tổng giá trị thanh toán của đơn hàng (VNĐ)"],
        ["status", "VARCHAR(20)", "NOT NULL", "Trạng thái xử lý: PENDING, CONFIRMED, PREPARING, SERVED, COMPLETED, CANCELLED"],
        ["payment_status", "VARCHAR(20)", "NOT NULL", "Trạng thái thanh toán: UNPAID, PAID, FAILED, REFUNDED"],
        ["payment_method", "VARCHAR(20)", "NOT NULL", "Phương thức thanh toán: VNPAY (Trực tuyến) hoặc CASH (Tiền mặt)"],
        ["vnpay_txn_ref", "VARCHAR(50)", "NULLABLE", "Mã giao dịch đối soát trả về từ cổng thanh toán VNPAY"],
        ["contact_name", "VARCHAR(120)", "NOT NULL", "Họ tên người liên hệ nhận bàn"],
        ["contact_phone", "VARCHAR(20)", "NOT NULL", "Số điện thoại người liên hệ"],
        ["contact_email", "VARCHAR(120)", "NULLABLE", "Email nhận biên nhận hóa đơn điện tử"],
        ["note", "VARCHAR(255)", "NULLABLE", "Ghi chú yêu cầu đặc biệt của khách hàng"],
        ["created_at", "TIMESTAMP", "NOT NULL", "Thời điểm tạo đơn hàng"]
    ]
    add_table_data(doc, tbl_orders_headers, tbl_orders_data, [Cm(2.8), Cm(2.8), Cm(3.8), Cm(6.6)])

    # Bảng 2.5: ORDER_ITEMS
    add_caption_table(doc, "Bảng 2.5: Từ điển dữ liệu bảng order_items (booking-order-service)")
    tbl_items_headers = ["Tên trường", "Kiểu dữ liệu", "Ràng buộc", "Mô tả nghiệp vụ"]
    tbl_items_data = [
        ["id", "BIGINT", "PK, Auto Increment", "Định danh duy nhất của chi tiết món gọi"],
        ["order_id", "BIGINT", "FK, NOT NULL", "Khóa ngoại tham chiếu đơn hàng (Cascade Delete)"],
        ["menu_item_id", "BIGINT", "NOT NULL", "Khóa ngoại tham chiếu món ăn trong thực đơn"],
        ["menu_item_name", "VARCHAR(120)", "NOT NULL", "Tên món ăn lưu vết lịch sử (không đổi khi thực đơn đổi tên)"],
        ["unit_price", "DECIMAL(12,2)", "NOT NULL", "Đơn giá món tại thời điểm đặt"],
        ["quantity", "INT", "NOT NULL", "Số lượng suất ăn khách đặt"],
        ["subtotal", "DECIMAL(12,2)", "NOT NULL", "Thành tiền của món (quantity * unit_price)"],
        ["note", "VARCHAR(255)", "NULLABLE", "Ghi chú chế biến riêng cho món (Ví dụ: Ít cay, không đường)"]
    ]
    add_table_data(doc, tbl_items_headers, tbl_items_data, [Cm(2.8), Cm(2.8), Cm(3.8), Cm(6.6)])

    # -------------------------------------------------------------------------
    # 2.2 CẤU TRÚC DỰ ÁN
    # -------------------------------------------------------------------------
    add_heading_2(doc, "2.2 CẤU TRÚC DỰ ÁN", "ch2_2")
    add_body_p(doc, "Dự án SmartOrder được kiến trúc theo mô hình Microservices phân tán hiện đại, phân tách hoàn toàn giữa tầng Backend xử lý nghiệp vụ doanh nghiệp và tầng Frontend giao diện trải nghiệm người dùng.")

    # 2.2.1 BACKEND
    add_heading_3(doc, "2.2.1 BACKEND (Spring Boot 3.4 Microservices)", "ch2_2_1")
    add_body_p(doc, "Hệ thống Backend được kiến trúc trên nền tảng Java 17 và Spring Boot 3.4, bao gồm trung tâm đăng ký dịch vụ Netflix Eureka Service Registry (:8761), cổng định tuyến tập trung Spring Cloud API Gateway (:8080) điều phối động (lb://) tới 3 dịch vụ vi mô nghiệp vụ độc lập (:8081, :8082, :8083), kết hợp Resilience4j Circuit Breaker, bộ nhớ đệm Redis và hàng đợi thông điệp RabbitMQ:")

    # Chèn Hình 2: Architecture
    add_picture_with_caption(doc, "docs/report_assets/diagrams/microservices_architecture.png",
                             "Hình 2: Sơ đồ kiến trúc tổng thể Microservices Backend", width=Inches(6.2))

    add_body_p(doc, "Nhiệm vụ cụ thể của từng dịch vụ vi mô trong hệ thống:", "a) ")
    add_bullet_p(doc, "Cổng truy cập tập trung xây dựng trên Spring Cloud Gateway WebFlux, đóng vai trò điểm vào duy nhất cho mọi yêu cầu HTTP REST và WebSocket STOMP (/api/v1/realtime) từ Frontend. Gateway định tuyến động lb:// qua Eureka Service Registry kèm Resilience4j Circuit Breaker riêng cho từng route (Auth, Catalog, AI Gemini, Booking), chuyển hướng lỗi về GatewayFallbackController (HTTP 503/504 JSON). Đồng thời Gateway cài đặt JwtAuthenticationGatewayFilter và GatewayJwtService xác thực JWT và kiểm tra quyền ADMIN/STAFF ngay tại biên (chặn vai trò nội bộ INTERNAL_BOOKING và path traversal); ResilientRedisRateLimiter & ClientRateLimitKeyResolver giới hạn tần suất theo Token Bucket trên Redis (tự chuyển về Local Bucket khi Redis ngưng); InternalPathBlockFilter chặn /api/v1/internal/**; GatewayRequestLoggingFilter gắn X-Correlation-Id; cùng GatewayGlobalErrorHandler và GatewayJsonErrorWriter chuẩn hóa lỗi JSON.", "1. api-gateway (:8080): ")
    add_bullet_p(doc, "Dịch vụ định danh và xác thực chạy trên cổng 8081. Đảm nhận nghiệp vụ đăng ký tài khoản khách hàng mới, xác thực thông tin đăng nhập, sinh mã JWT chứa thông tin định danh và quyền hạn (Claims: id, username, role). Quản lý cấu hình Spring Security Filter Chain, giải mã JWT cho các yêu cầu bảo mật, đồng thời tích hợp dịch vụ Google OAuth2 Login tiếp nhận mã Token ID từ Google Identity để tự động xác thực và kích hoạt tài khoản.", "2. auth-user-service (:8081): ")
    add_bullet_p(doc, "Dịch vụ quản trị thực đơn và cơ sở vật chất bàn ăn chạy trên cổng 8082. Quản lý 22 món ăn Bếp Việt và sơ đồ bàn ăn; tích hợp Cloudinary Java SDK tải ảnh món ăn lên CDN, sinh mã QR ma trận bằng ZXing Core và tích hợp Trợ lý AI Google Gemini (AiRecommendationService) tư vấn mâm cơm theo ngân sách. Dịch vụ đồng thời triển khai bộ nhớ đệm Redis (RedisCacheConfig, ResilientRedisCacheErrorHandler) giúp tăng tốc truy vấn thực đơn và TablesPublisher đẩy sự kiện qua module dùng chung realtime-outbox (bảng realtime_outbox -> RabbitMQ STOMP).", "3. catalog-table-service (:8082): ")
    add_bullet_p(doc, "Dịch vụ nghiệp vụ lõi chạy trên cổng 8083. Quản lý toàn bộ vòng đời đơn đặt bàn và gọi món qua QR, áp dụng khóa chống trùng bàn TableReservationLock và giao tiếp liên dịch vụ qua CatalogTableClient dùng @LoadBalanced RestClient định danh tới http://catalog-table-service kèm JWT nội bộ ngắn hạn 2 phút (InternalTokenProvider) và mạch ngắt Resilience4j (catalogService, ném CatalogServiceUnavailableException HTTP 503 khi Catalog Service gián đoạn) để đối soát giá gốc từ máy chủ. Dịch vụ tích hợp cổng thanh toán VNPAY (HMAC-SHA512 & IPN), gửi email xác nhận qua Gmail SMTP, kết xuất hóa đơn PDF (OpenPDF), thống kê doanh thu (StatisticsService), đồng thời mở điểm cuối WebSocket STOMP Relay (/api/v1/realtime) cùng OrdersPublisher và module realtime-outbox đồng bộ Bếp KDS tin cậy qua RabbitMQ.", "4. booking-order-service (:8083): ")
    add_bullet_p(doc, "Trung tâm khám phá dịch vụ (Service Discovery) xây dựng trên Spring Cloud Netflix Eureka Server (@EnableEurekaServer) chạy tại cổng 8761 cùng thư viện nội bộ realtime-outbox (OutboxWriter, OutboxStore, OutboxRelay, RabbitOutboxSender, OutboxProperties). Toàn bộ 4 ứng dụng (api-gateway, auth-user-service, catalog-table-service, booking-order-service) tự động đăng ký danh tính và gửi heartbeat định kỳ về Eureka, giúp loại bỏ hoàn toàn URL tĩnh và sẵn sàng mở rộng nhiều instance cân bằng tải.", "5. service-registry (:8761) & Thư viện realtime-outbox: ")

    add_body_p(doc, "Cấu trúc phân tầng bên trong mỗi Microservice tuân thủ nghiêm ngặt nguyên lý Layered Clean Architecture:", "b) ")
    add_bullet_p(doc, "Chứa các REST Controller tiếp nhận các yêu cầu HTTP (GET, POST, PUT, DELETE) từ Frontend, kiểm tra hợp lệ dữ liệu đầu vào (@Valid, @RequestBody), ủy thác xử lý cho tầng Service và đóng gói phản hồi chuẩn ResponseEntity.", "Tầng Controller (Presentation Layer): ")
    add_bullet_p(doc, "Chứa các giao diện và lớp hiện thực logic nghiệp vụ (Service Interfaces & Implementations), quản lý giao dịch (@Transactional), tích hợp các thư viện bên thứ ba (VNPay, Gemini AI, OpenPDF, Cloudinary, Mail).", "Tầng Service (Business Logic Layer): ")
    add_bullet_p(doc, "Kế thừa JpaRepository của Spring Data JPA, chịu trách nhiệm trừu tượng hóa toàn bộ các câu truy vấn cơ sở dữ liệu, hỗ trợ phân trang, sắp xếp và tối ưu câu lệnh SQL.", "Tầng Repository (Data Access Layer): ")
    add_bullet_p(doc, "Định nghĩa các thực thể JPA (@Entity, @Table, @Column, @Id) ánh xạ trực tiếp với các bảng cơ sở dữ liệu quan hệ.", "Tầng Entity (Domain Model): ")
    add_bullet_p(doc, "Bao gồm các đối tượng truyền tải dữ liệu Request/Response DTO, giúp phân tách tuyệt đối giữa mô hình dữ liệu lưu trữ nội bộ và dữ liệu công khai trên API.", "Tầng DTO (Data Transfer Object): ")
    add_bullet_p(doc, "Chứa các lớp cấu hình và lọc hệ thống: SecurityConfig (CORS, CSRF, JWT), RestClientConfig (@LoadBalanced RestClient định tuyến qua Eureka cùng @Primary plainRestClientBuilder), cấu hình Resilience4j Circuit Breaker & GatewayFallbackController (bảo vệ định tuyến biên và gọi liên dịch vụ CatalogTableClient), cấu hình Redis Cache (RedisCacheConfig, ResilientRedisCacheErrorHandler), cầu nối STOMP thời gian thực (RealtimeWebSocketConfig, RealtimeStompAccess), cùng bộ lọc bảo mật, giới hạn tần suất và xử lý lỗi tại API Gateway (JwtAuthenticationGatewayFilter, GatewayJwtService, RateLimitConfiguration, ResilientRedisRateLimiter, ClientRateLimitKeyResolver, InternalPathBlockFilter, GatewayRequestLoggingFilter, GatewayJsonErrorWriter).", "Tầng Configuration & Infrastructure: ")
    add_bullet_p(doc, "Toàn bộ 6 module Maven Backend (gồm thư viện realtime-outbox và 5 ứng dụng chạy riêng :8761, :8080, :8081, :8082, :8083), Redis, RabbitMQ (kích hoạt sẵn plugin rabbitmq_stomp), MySQL 8.0 (chạy init-dbs.sql khởi tạo 3 cơ sở dữ liệu tách biệt auth_db, catalog_db, booking_db) và Frontend được đóng gói đồng bộ thành 9 container qua Dockerfile và docker-compose.yml; trên môi trường Cloud, pipeline GitHub Actions (.github/workflows/ci-cd.yml) tự động kiểm thử (verify) và triển khai toàn bộ cụm container lên máy chủ Oracle Cloud VM (deploy-oracle qua rsync và docker compose), đồng thời hỗ trợ kết nối tùy chọn tới 3 cụm TiDB Cloud Serverless SSL qua bộ biến AUTH_DB_*, CATALOG_DB_*, BOOKING_DB_*.", "Hạ tầng Đóng gói Container & CI/CD: ")

    # 2.2.2 FRONTEND
    add_heading_3(doc, "2.2.2 FRONTEND (React 19, TypeScript, Vite, Tailwind CSS)", "ch2_2_2")
    add_body_p(doc, "Giao diện người dùng được xây dựng hoàn toàn dưới dạng Ứng dụng Web Trang đơn (Single Page Application - SPA) hiện đại, tận dụng sức mạnh xử lý hiệu năng cao của thư viện React 19 kết hợp ngôn ngữ định kiểu tĩnh an toàn TypeScript và công cụ đóng gói Vite siêu tốc:")

    add_bullet_p(doc, "Tổ chức giao diện theo các khối thành phần tái sử dụng cao như Header, Footer, MenuCard, TableCard, Modal, StatusBadge, CartDrawer, Alert...", "Thiết kế hướng thành phần (Component-Driven Design): ")
    add_bullet_p(doc, "Toàn bộ giao diện sử dụng hệ thống tiện ích của Tailwind CSS, thiết kế theo định hướng 'Mobile-First' đảm bảo hiển thị hoàn mỹ trên mọi kích thước màn hình từ điện thoại thông minh, máy tính bảng đến máy tính để bàn.", "Hệ thống phong cách và giao diện đáp ứng (Responsive Tailwind CSS): ")
    add_bullet_p(doc, "Hệ thống quản lý dữ liệu toàn cục gọn nhẹ bằng thư viện Zustand gồm useAuthStore (lưu trữ JWT token, thông tin định danh và quyền người dùng) và useCartStore (quản lý giỏ hàng, số lượng, ghi chú món ăn và đồng bộ tự động vào LocalStorage).", "Quản lý trạng thái tập trung (Zustand State Management): ")
    add_bullet_p(doc, "Trong client.ts, toàn bộ các cuộc gọi API (authApi, catalogApi, bookingApi) được định tuyến qua một điểm truy cập API Gateway duy nhất (mặc định /api/v1 qua proxy Vite/Nginx hoặc biến môi trường VITE_API_GATEWAY_URL) kèm Axios Interceptor tự động đính kèm JWT Bearer Token. Song song đó, custom hook useRealtimeData.ts sử dụng thư viện @stomp/stompjs kết nối WebSocket STOMP tới /api/v1/realtime, hiển thị trạng thái qua RealtimeStatus.tsx và tự động dự phòng polling mỗi 15 giây khi mất kết nối.", "Tầng dịch vụ API tích hợp qua Gateway & Đồng bộ thời gian thực: ")

    # -------------------------------------------------------------------------
    # 2.3 GIAO DIỆN
    # -------------------------------------------------------------------------
    add_heading_2(doc, "2.3 GIAO DIỆN", "ch2_3")
    add_body_p(doc, "Hệ thống SmartOrder sở hữu hệ thống giao diện trực quan gồm 18 màn hình và hộp thoại chức năng chính, được thiết kế đồng bộ theo tông màu văn hóa ẩm thực Bếp Việt (vàng đồng, nâu gỗ trầm, đỏ gạch) mang lại trải nghiệm ấm cúng, sang trọng và thuận tiện tối đa cho cả khách hàng lẫn nhân viên nhà hàng.")

    # 2.3.1 Giao diện quản trị
    add_heading_3(doc, "2.3.1 Giao diện quản trị (Nhóm người dùng Quản lý và Nhân viên)", "ch2_3_1")
    add_body_p(doc, "Phân hệ quản trị và vận hành nội bộ cung cấp các công cụ trực quan hỗ trợ quản trị viên điều hành kinh doanh và giúp nhân viên Bếp / Phục vụ xử lý đơn hàng nhịp nhàng:")

    add_body_p(doc, "Màn hình Quản trị Thực đơn món ăn cho phép người quản lý theo dõi toàn bộ danh sách món ăn, tìm kiếm nhanh và xem tình trạng còn món hay tạm hết:", "a) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_03_admin_menu.png",
                             "Hình 3: Giao diện quản trị - Danh sách thực đơn món ăn")

    add_body_p(doc, "Màn hình Thêm và chỉnh sửa món ăn tích hợp trực tiếp khả năng tải ảnh từ máy tính lên máy chủ đám mây Cloudinary thông qua API:", "b) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_04_admin_add_dish.png",
                             "Hình 4: Giao diện quản trị - Thêm và chỉnh sửa món ăn")

    add_body_p(doc, "Màn hình Quản trị Sơ đồ bàn ăn và Tạo mã QR in ấn cho phép quản lý toàn bộ các bàn trong nhà hàng và tải ảnh mã QR ZXing định dạng PNG chất lượng cao để in ấn dán tại bàn:", "c) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_05_admin_tables.png",
                             "Hình 5: Giao diện quản trị - Quản lý bàn ăn và tạo mã QR")

    add_body_p(doc, "Màn hình điều phối Bếp KDS (Kitchen Display System) trực quan với các thẻ lọc trạng thái theo thời gian thực giúp đầu bếp nắm bắt kịp thời các đơn món vừa được đặt và cập nhật tiến độ chế biến:", "d) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_06_staff_kds.png",
                             "Hình 6: Giao diện nhân viên - Màn hình Bếp KDS điều phối món")

    add_body_p(doc, "Màn hình Quản lý Sơ đồ bàn nhân viên phục vụ hỗ trợ nhân viên tiếp đón khách hàng đến nhận bàn, chuyển bàn và kết thúc ca phục vụ bàn:", "e) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_07_staff_tables.png",
                             "Hình 7: Giao diện nhân viên - Quản lý sơ đồ bàn và tiếp nhận khách")

    add_body_p(doc, "Màn hình Thống kê doanh thu cung cấp các biểu đồ trực quan về tổng doanh thu bán hàng, tổng số đơn đặt bàn và danh sách các món ăn được ưa chuộng nhất:", "f) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_08_admin_stats.png",
                             "Hình 8: Giao diện quản trị - Báo cáo thống kê doanh thu")

    # 2.3.2 Giao diện người dùng
    add_heading_3(doc, "2.3.2 Giao diện người dùng (Khách vãng lai và Khách hàng thành viên)", "ch2_3_2")
    add_body_p(doc, "Phân hệ người dùng trực tuyến được thiết kế tối ưu hóa trải nghiệm khách hàng với tốc độ tải trang nhanh chóng và thao tác gọi món trực quan:")

    add_body_p(doc, "Trang chủ giới thiệu không gian văn hóa ẩm thực truyền thống Bếp Việt, nổi bật với biểu tượng mâm cơm đoàn viên và các thông điệp chào đón thực khách:", "a) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_09_user_home.png",
                             "Hình 9: Giao diện người dùng - Trang chủ Nhà hàng Bếp Việt")

    add_body_p(doc, "Trang Thực đơn ẩm thực 22 món cho phép thực khách lọc món theo phân loại ẩm thực, xem hình ảnh sắc nét, giá bán và thêm món vào giỏ hàng:", "b) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_10_user_menu.png",
                             "Hình 10: Giao diện người dùng - Thực đơn ẩm thực 22 món")

    add_body_p(doc, "Trang Tra cứu sơ đồ bàn trực quan hiển thị vị trí các bàn ăn theo từng tầng và khu vực phòng VIP kèm tình trạng bàn trống thời gian thực:", "c) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_11_user_tables.png",
                             "Hình 11: Giao diện người dùng - Tra cứu sơ đồ bàn trực quan")

    add_body_p(doc, "Giao diện Gọi món tại bàn chuyên biệt khi quét mã QR dán tại bàn, tự động nhận diện số bàn và hỗ trợ gọi món trực tiếp:", "d) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_12_user_qr_order.png",
                             "Hình 12: Giao diện người dùng - Gọi món tại bàn qua mã QR")

    add_body_p(doc, "Trang Đăng nhập tài khoản hỗ trợ phương thức đăng nhập tiêu chuẩn và đăng nhập nhanh 1-chạm bảo mật thông qua Google OAuth2 Identity:", "e) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_13_user_login.png",
                             "Hình 13: Giao diện người dùng - Đăng nhập tài khoản & Google OAuth2")

    add_body_p(doc, "Trang Đăng ký tài khoản khách hàng mới với cơ chế kiểm tra hợp lệ dữ liệu ngay tại máy khách trước khi gửi về máy chủ:", "f) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_14_user_register.png",
                             "Hình 14: Giao diện người dùng - Đăng ký tài khoản khách hàng")

    add_body_p(doc, "Trang Đặt bàn trước trực tuyến cho phép thực khách chọn ngày giờ dùng bữa, số lượng người, lựa chọn bàn ưng ý và chọn trước thực đơn món ăn:", "g) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_15_user_booking.png",
                             "Hình 15: Giao diện người dùng - Đặt bàn trước và chọn thực đơn")

    add_body_p(doc, "Trang Giỏ hàng hiển thị chi tiết các món ăn đã chọn, tổng chi phí tạm tính và các tùy chọn phương thức thanh toán linh hoạt:", "h) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_16_user_cart.png",
                             "Hình 16: Giao diện người dùng - Giỏ hàng và tiến hành thanh toán")

    add_body_p(doc, "Trang Tiếp nhận kết quả thanh toán trực tuyến từ cổng VNPAY hiển thị thông tin biên nhận thanh toán thành công và mã giao dịch đối soát:", "i) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_17_user_vnpay_return.png",
                             "Hình 17: Giao diện người dùng - Tiếp nhận kết quả thanh toán VNPAY")

    add_body_p(doc, "Trang Lịch sử đặt bàn và đơn hàng cá nhân hỗ trợ khách hàng theo dõi chi tiết tiến trình phục vụ, danh sách món gọi và trạng thái thanh toán:", "j) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_18_user_my_orders.png",
                             "Hình 18: Giao diện người dùng - Lịch sử đặt bàn và đơn hàng cá nhân")

    add_body_p(doc, "Hộp thoại xem trước và tải về Hóa đơn thanh toán điện tử định dạng PDF được kết xuất động từ thư viện OpenPDF với đầy đủ thông tin đối soát:", "k) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_18b_user_invoice_pdf.png",
                             "Hình 19: Giao diện người dùng - Xem trước và tải Hóa đơn điện tử PDF")

    add_body_p(doc, "Modal Trợ lý Trí tuệ Nhân tạo AI Gemini phối vị và gợi ý mâm cơm gia đình cân đối ngân sách, số người ăn cùng nút thêm toàn bộ thực đơn vào giỏ hàng chỉ với một chạm:", "l) ")
    add_picture_with_caption(doc, "docs/report_assets/ui_screens/hinh_19_user_ai_planner.png",
                             "Hình 20: Giao diện người dùng - Trợ lý AI Gemini tư vấn mâm cơm")
