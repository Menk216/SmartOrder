import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from report_gen.styles import (
    add_heading_1, add_heading_2, add_heading_3,
    add_body_p, add_bullet_p, add_caption_table, add_table_data,
    soften_long_tokens, COLOR_BLACK
)

def build_chapter_3(doc):
    # =========================================================================
    # CHƯƠNG 3: KẾT LUẬN
    # =========================================================================
    add_heading_1(doc, "CHƯƠNG 3: KẾT LUẬN", "ch3")

    add_body_p(doc, "Sau thời gian nghiêm túc nghiên cứu, thiết kế và phát triển thực nghiệm, nhóm sinh viên đã hoàn thành xuất sắc toàn bộ các mục tiêu đề ra cho đồ án học phần Chuyên Đề J2EE. Đề tài \"Xây dựng Hệ thống Quản lý Đặt bàn và Gọi món Trực tuyến - Nhà hàng Ẩm thực Bếp Việt (SmartOrder)\" không chỉ chứng minh khả năng làm chủ nền tảng công nghệ Java doanh nghiệp hiện đại mà còn mang lại một sản phẩm phần mềm có tính ứng dụng thực tiễn cao, sẵn sàng phục vụ quy trình chuyển đổi số trong lĩnh vực ẩm thực.")

    # 3.1 PHẦN TRĂM ĐÓNG GÓP CỦA TỪNG THÀNH VIÊN
    add_heading_2(doc, "3.1 PHẦN TRĂM ĐÓNG GÓP CỦA TỪNG THÀNH VIÊN", "ch3_1")
    add_body_p(doc, "Dự án được triển khai với sự cộng tác chặt chẽ, tinh thần trách nhiệm cao và sự phân công công việc đồng đều, khoa học giữa 3 thành viên trong nhóm. Mọi thành viên đều hoàn thành toàn diện các hạng mục công việc được giao phó với chất lượng cao:")

    add_caption_table(doc, "Bảng 3.1: Bảng phân công nhiệm vụ và tỷ lệ đóng góp của từng thành viên (33.3% / người)")
    headers = ["STT", "Họ và tên", "MSSV", "Phân hệ Spring Boot 3, Frontend React & Nhiệm vụ đảm trách", "Tỷ lệ"]
    data = [
        [
            "1",
            "Đinh Phúc Thịnh\n(Nhóm trưởng)",
            "3122560072",
            "- Spring Boot 3 (booking-order-service, api-gateway, service-registry, realtime-outbox & Real-time STOMP): Thiết kế kiến trúc Microservices; Xây dựng Netflix Eureka Service Registry (:8761, ServiceRegistryApplication) và nâng cấp định tuyến động lb:// + Resilience4j Circuit Breaker tại API Gateway (:8080: ApiGatewayApplication, GatewayFallbackController, JwtAuthenticationGatewayFilter, ResilientRedisRateLimiter & ClientRateLimitKeyResolver, InternalPathBlockFilter, GatewayRequestLoggingFilter, GatewayGlobalErrorHandler); Hiện thực Entity/Repository (ReservationOrder, OrderItem, TableReservationLock khóa chống trùng bàn); Xây dựng BookingOrderController, StaffOrderController, PaymentController, BookingOrderService; Giao tiếp liên dịch vụ qua CatalogTableClient (@LoadBalanced RestClient, JWT nội bộ 2 phút từ InternalTokenProvider, Circuit Breaker catalogService & CatalogServiceUnavailableException); Xây dựng WebSocket STOMP Relay qua RabbitMQ (RealtimeWebSocketConfig, RealtimeStompAccess, OrdersPublisher) và thư viện Transactional Outbox (realtime-outbox: OutboxWriter, OutboxStore, OutboxRelay, RabbitOutboxSender, OutboxProperties); Hiện thực VnPayService (HMAC-SHA512 & IPN); 17 bộ JUnit 5 Test (ServiceRegistryApplicationTest, CatalogTableClientResilienceTest, ApiGatewayApplicationTest, GatewayJwtServiceTest, ClientRateLimitKeyResolverTest, ResilientRedisRateLimiterTest, OutboxRelayTest, OutboxStoreTest, OutboxTransactionTest, RealtimeStompAccessTest, BookingOrderServiceTest, VnPayServiceTest, StaffOrderControllerTest, BookingCustomerControllerTest, PaymentControllerTest, StaffOrderServiceTest, InternalTokenProviderTest).\n- Frontend React 19: BookingAndOrderPage, QrTableOrderPage, StaffOrderKitchenPage (đồng bộ KDS real-time qua useRealtimeData), VnPayReturnPage, CartDrawer, useCartStore.",
            "33.3%"
        ],
        [
            "2",
            "Trịnh Thế Mạnh\n(Thành viên)",
            "3123410211",
            "- Spring Boot 3 (catalog-table-service - Thực đơn, Bàn ăn, Redis Cache, QR, AI & RabbitMQ Tables): Thiết kế ERD và CSDL 5 thực thể; Hiện thực toàn bộ dịch vụ cổng 8082 (MenuItem, DiningTable, MenuService, DiningTableService, DataInitializer nạp sẵn 22 món & 10 bàn); Xây dựng API công khai, nhân viên, quản trị và nội bộ (PublicMenu/TableController, StaffTableController, AdminMenu/TableController, InternalTableController); Thiết lập bộ nhớ đệm Redis (RedisCacheConfig, CacheNames, MenuCacheKeys, ResilientRedisCacheErrorHandler) và TablesPublisher đẩy sự kiện qua RabbitMQ; Tích hợp CloudinaryService, QrCodeGeneratorService (ZXing) và AiRecommendationService (Google Gemini); 6 bộ JUnit 5 Test (CatalogPublicServiceTest, CatalogPublicControllerTest, AdminCatalogControllerTest, AiRecommendationServiceTest, RedisCacheConfigTest, MenuCacheIntegrationTest).\n- Frontend React 19: HomePage, PublicMenuPage, TableLookupPage, AiFoodAssistantModal, AdminMenuManagementPage, AdminTableQrPage, StaffTableManagementPage.",
            "33.3%"
        ],
        [
            "3",
            "Nguyễn Hoàng Sang\n(Thành viên)",
            "3122410356",
            "- Spring Boot 3 (auth-user-service, Module PDF/Email/Thống kê :8083 & Docker/CI-CD): Hiện thực toàn bộ dịch vụ cổng 8081 với Spring Security 6, JwtService, JwtAuthenticationFilter, GoogleTokenVerifierServiceImpl (OAuth2), BCrypt, AuthController, AdminUserController; Hiện thực 3 module trong :8083 gồm PdfInvoiceService (OpenPDF), EmailNotificationService (Gmail SMTP), StatisticsService & AdminStatisticsController; Triển khai Docker Compose 9 containers (MySQL 8.0, Redis 7, RabbitMQ 4.3, 5 dịch vụ Backend gồm Eureka :8761, Frontend Nginx) và GitHub Actions CI/CD lên Oracle Cloud VM; 5 bộ JUnit 5 Test BE (AuthControllerTest, AuthServiceTest, GoogleTokenVerifierServiceImplTest, PdfInvoiceServiceTest, StatisticsServiceTest).\n- Frontend React 19 (kèm 3 bộ Test Vitest): LoginPage, RegisterPage, MyOrdersHistoryPage, InvoicePreviewModal, AdminUsersPage, AdminRevenueStatsPage, RoleGuard, useAuthStore, client.ts & RealtimeStatus (apiGatewayClient.test.ts, payment.test.ts, reservationTime.test.ts).",
            "33.3%"
        ]
    ]
    add_table_data(doc, headers, data, [Cm(1.0), Cm(2.6), Cm(2.2), Cm(8.9), Cm(1.3)], allow_row_split=True)

    # 3.2 ĐÁNH GIÁ KẾT QUẢ ĐẠT ĐƯỢC
    add_heading_2(doc, "3.2 ĐÁNH GIÁ KẾT QUẢ ĐẠT ĐƯỢC", "ch3_2")
    add_body_p(doc, "Đối chiếu với các yêu cầu kỹ thuật và nghiệp vụ được giao trong học phần Chuyên Đề J2EE, đồ án đã gặt hái được những kết quả nổi bật sau:", "a) Ưu điểm và thành quả đạt được: ")

    add_bullet_p(doc, "Hệ thống được xây dựng chuẩn mực theo kiến trúc phân tán Microservices hoàn chỉnh gồm Netflix Eureka Service Registry (:8761) và Spring Cloud API Gateway (:8080) định tuyến động lb:// kèm Resilience4j Circuit Breaker điều phối 3 dịch vụ nghiệp vụ độc lập (Auth :8081, Catalog :8082, Booking :8083) theo chuẩn Database per Service (3 cụm cơ sở dữ liệu độc lập auth_db, catalog_db, booking_db trên TiDB Cloud Serverless SSL), kết hợp Redis Cache tăng tốc truy vấn thực đơn và RabbitMQ STOMP Broker bảo đảm cô lập dữ liệu và mở rộng linh hoạt.")
    add_bullet_p(doc, "Áp dụng đầy đủ và thành thạo các công nghệ nền tảng cốt lõi của hệ sinh thái Spring Framework: Spring Boot 3.4, Spring Data JPA / Hibernate, Spring Security 6, Spring Web RESTful API và Spring Mail.")
    add_bullet_p(doc, "Hiện thực thành công trọn vẹn 9 phân hệ chức năng và kỹ thuật nâng cao: đồng bộ thời gian thực Bếp KDS và Sơ đồ bàn qua WebSocket (STOMP) + RabbitMQ kết hợp mẫu Transactional Outbox (realtime-outbox), Service Discovery qua Eureka (:8761) cùng định tuyến động lb://, Resilience4j Circuit Breaker chịu lỗi tại biên lẫn gọi liên dịch vụ, xác thực JWT tại biên và giới hạn tần suất Redis Rate Limiting tại Spring Cloud API Gateway kết hợp Redis Menu Cache, đăng nhập Google OAuth2, xác thực JWT không trạng thái (kèm JWT nội bộ 2 phút giữa các service), thanh toán VNPAY HMAC-SHA512 + IPN, gửi mail Gmail SMTP, xuất hóa đơn PDF OpenPDF, sinh mã QR ZXing và Trợ lý AI Google Gemini.")
    add_bullet_p(doc, "Giao diện người dùng Single Page Application React 19 hiện đại, thẩm mỹ, tải trang cực nhanh, tối ưu hóa trải nghiệm khách hàng với màn hình điều phối Bếp KDS và sơ đồ bàn ăn trực quan.")
    add_bullet_p(doc, "Hỗ trợ đa dạng môi trường triển khai linh hoạt theo từng dịch vụ: 3 cơ sở dữ liệu H2 In-Memory cô lập khi kiểm thử (28 bộ JUnit 5 BE + 3 bộ Vitest FE = 31 bộ test), MySQL 8.0 tách 3 schema trong Docker Compose (9 containers) và triển khai tự động qua GitHub Actions (deploy-oracle) lên máy chủ Oracle Cloud VM (hỗ trợ tùy chọn 3 cụm TiDB Cloud Serverless SSL).")

    # 3.3 HƯỚNG PHÁT TRIỂN
    add_heading_2(doc, "3.3 HƯỚNG PHÁT TRIỂN", "ch3_3")
    add_body_p(doc, "Bên cạnh những thành quả xuất sắc đã đạt được, do giới hạn về mặt thời gian thực hiện học kỳ và nguồn lực nhóm, đề tài vẫn còn một số điểm có thể tiếp tục hoàn thiện và nâng cấp:", "a) Những hạn chế hiện tại: ")

    add_bullet_p(doc, "Hệ thống hiện đã hoàn thiện đồng bộ thời gian thực cho Bếp KDS / Sơ đồ bàn (WebSocket STOMP + RabbitMQ), cổng truy cập tập trung Spring Cloud API Gateway và bộ nhớ đệm Redis cho thực đơn; tuy nhiên, bộ dữ liệu khởi tạo (data.sql) mới dừng ở quy mô trình diễn chức năng (5 tài khoản, 10 bàn, 22 món, 25 đơn) nên chưa thực hiện kiểm thử chịu tải quy mô lớn (Stress Test / Load Test).")
    add_bullet_p(doc, "Hệ thống mới tập trung phát triển trên nền tảng Web Application (Responsive), chưa xây dựng ứng dụng di động chuyên biệt (Native Mobile App) dành riêng cho nhân viên phục vụ tại bàn.")
    add_bullet_p(doc, "Chưa hỗ trợ quản lý chuỗi nhiều nhà hàng (Multi-branch) trên cùng một phiên bản triển khai cơ sở dữ liệu.")

    add_body_p(doc, "Nhằm phát triển SmartOrder trở thành một giải pháp chuyển đổi số toàn diện và có tính thương mại hóa cao trong tương lai, nhóm dự kiến mở rộng các hướng nghiên cứu sau:", "b) Định hướng nâng cấp trong tương lai: ")

    add_bullet_p(doc, "Phát triển ứng dụng di động đa nền tảng bằng Flutter (Android/iOS) dành riêng cho nhân viên phục vụ, cho phép nhân viên nhận thông báo gọi món rung trên điện thoại cầm tay và quét mã kiểm tra thẻ thành viên nhanh chóng.")
    add_bullet_p(doc, "Nâng cấp kiến trúc dữ liệu hỗ trợ mô hình Đa chi nhánh (Multi-tenancy), cho phép một thương hiệu ẩm thực quản lý hàng chục cơ sở nhà hàng với thực đơn và sơ đồ bàn riêng biệt trên cùng một nền tảng điện toán đám mây.")
    add_bullet_p(doc, "Ứng dụng các thuật toán học máy (Machine Learning) và phân tích dữ liệu lớn để dự báo nhu cầu tiêu thụ món ăn theo thời tiết, ngày lễ, từ đó đưa ra khuyến nghị nhập nguyên liệu tự động cho bộ phận bếp nhằm giảm thiểu lãng phí thực phẩm.")

    # TÀI LIỆU THAM KHẢO
    add_heading_1(doc, "TÀI LIỆU THAM KHẢO", "references")

    refs = [
        "[1] Oracle Corporation, \"Java Platform, Enterprise Edition (Java EE) Specification and Documentation\", Oracle Technical Network, 2023. [Trực tuyến]. Địa chỉ: https://www.oracle.com/java/technologies/java-ee-glance.html",
        "[2] VMware Tanzu, \"Spring Boot Reference Documentation (Version 3.4)\", Spring.io, 2024. [Trực tuyến]. Địa chỉ: https://docs.spring.io/spring-boot/docs/current/reference/html/",
        "[3] VMware Tanzu, \"Spring Security Architecture & Reference Guide\", Spring.io, 2024. [Trực tuyến]. Địa chỉ: https://docs.spring.io/spring-security/reference/",
        "[4] Meta Platforms Inc., \"React 19 Documentation - The Library for Web and Native User Interfaces\", React.dev, 2024. [Trực tuyến]. Địa chỉ: https://react.dev/",
        "[5] Cổng thanh toán VNPAY, \"Tài liệu tích hợp kỹ thuật VNPAY Merchant Payment Gateway API v2.1.0\", VNPAY Sandbox Documentation, 2024. [Trực tuyến]. Địa chỉ: https://sandbox.vnpayment.vn/apis/docs/",
        "[6] Google Cloud, \"Gemini API Developer Guide - REST and Interaction Protocols\", Google AI for Developers, 2024. [Trực tuyến]. Địa chỉ: https://ai.google.dev/docs",
        "[7] Cloudinary Ltd., \"Cloudinary Java SDK Integration and Image Management Guide\", Cloudinary Documentation, 2024. [Trực tuyến]. Địa chỉ: https://cloudinary.com/documentation/java_integration",
        "[8] LibrePDF, \"OpenPDF - Free Java PDF Library for Creating and Editing PDF Documents\", GitHub Repository, 2024. [Trực tuyến]. Địa chỉ: https://github.com/LibrePDF/OpenPDF",
        "[9] ZXing Authors, \"ZXing ('Zebra Crossing') Multi-format 1D/2D Barcode Image Processing Library\", GitHub Repository, 2024. [Trực tuyến]. Địa chỉ: https://github.com/zxing/zxing",
        "[10] Martin Fowler, \"Microservices - A Definition of This New Architectural Term\", Martinfowler.com, 2014. [Trực tuyến]. Địa chỉ: https://martinfowler.com/articles/microservices.html",
        "[11] VMware Tanzu & Redis Ltd., \"Spring Cloud Gateway, Spring Data Redis & RabbitMQ STOMP Relay Reference Documentation\", Spring.io / RabbitMQ.com, 2024. [Trực tuyến]. Địa chỉ: https://docs.spring.io/spring-cloud-gateway/reference/"
    ]

    for ref in refs:
        p_ref = doc.add_paragraph()
        p_ref.alignment = docx.enum.text.WD_ALIGN_PARAGRAPH.JUSTIFY
        p_ref.paragraph_format.left_indent = Cm(1.0)
        p_ref.paragraph_format.first_line_indent = Cm(-1.0)
        p_ref.paragraph_format.space_before = Pt(0)
        p_ref.paragraph_format.space_after = Pt(6)
        p_ref.paragraph_format.line_spacing = 1.25
        r = p_ref.add_run(soften_long_tokens(ref))
        r.font.name = "Times New Roman"
        r.font.size = Pt(11)
        r.font.color.rgb = COLOR_BLACK
