import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from report_gen.styles import (
    add_heading_1, add_heading_2, add_heading_3,
    add_body_p, add_bullet_p, add_caption_table, add_table_data,
    COLOR_BLACK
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

    add_caption_table(doc, "Bảng 3.1: Bảng phân công nhiệm vụ và tỷ lệ hoàn thành công việc của các thành viên")
    headers = ["STT", "Họ và tên", "MSSV", "Vai trò & Nhiệm vụ đảm trách chính", "Đánh giá (%)"]
    data = [
        [
            "1",
            "Đinh Phúc Thịnh",
            "3122560072",
            "Nhóm trưởng - Thiết kế kiến trúc tổng thể Microservices; Hiện thực dịch vụ nghiệp vụ lõi booking-order-service (cổng 8083); Tích hợp cổng thanh toán trực tuyến VNPAY Sandbox (chữ ký số HMAC-SHA512 & IPN); Xây dựng dịch vụ kết xuất hóa đơn thanh toán PDF động bằng thư viện OpenPDF; Tích hợp thư viện ZXing sinh mã QR ma trận hai chiều cho từng bàn ăn; Chủ trì kiểm thử tích hợp hệ thống và biên soạn báo cáo kỹ thuật.",
            "100%"
        ],
        [
            "2",
            "Trịnh Thế Mạnh",
            "3123410211",
            "Thành viên - Thiết kế mô hình quan hệ thực thể (ERD) và từ điển dữ liệu CSDL quan hệ 5 thực thể cốt lõi; Hiện thực dịch vụ catalog-table-service (cổng 8082); Xây dựng danh mục và dữ liệu 22 món ăn truyền thống Bếp Việt; Quản trị sơ đồ bàn ăn theo các khu vực (Tầng 1, Tầng 2, Phòng VIP, Sân vườn); Tích hợp dịch vụ lưu trữ đám mây Cloudinary API hỗ trợ upload ảnh món ăn; Nghiên cứu và hiện thực phân hệ Trợ lý Trí tuệ Nhân tạo Google AI Gemini tư vấn mâm cơm gia đình Bếp Việt.",
            "100%"
        ],
        [
            "3",
            "Nguyễn Hoàng Sang",
            "3122410356",
            "Thành viên - Hiện thực dịch vụ auth-user-service (cổng 8081); Thiết lập chuỗi bảo mật Spring Security 6, cơ chế xác thực JWT Stateless và đăng nhập 1-chạm Google OAuth2 Identity; Xây dựng module tự động gửi email hóa đơn và mã xác nhận qua Gmail SMTP; Phụ trách toàn bộ kiến trúc và phát triển tầng Frontend Single Page Application bằng React 19, TypeScript, Vite và Tailwind CSS; Hiện thực đầy đủ các màn hình và hộp thoại giao diện khách hàng, bếp điều phối KDS và quản trị Admin.",
            "100%"
        ]
    ]
    add_table_data(doc, headers, data, [Cm(1.0), Cm(3.2), Cm(2.2), Cm(8.2), Cm(1.8)])

    # 3.2 ĐÁNH GIÁ KẾT QUẢ ĐẠT ĐƯỢC
    add_heading_2(doc, "3.2 ĐÁNH GIÁ KẾT QUẢ ĐẠT ĐƯỢC", "ch3_2")
    add_body_p(doc, "Đối chiếu với các yêu cầu kỹ thuật và nghiệp vụ được giao trong học phần Chuyên Đề J2EE, đồ án đã gặt hái được những kết quả nổi bật sau:", "a) Ưu điểm và thành quả đạt được: ")

    add_bullet_p(doc, "Hệ thống được thiết kế theo đúng chuẩn kiến trúc phần mềm phân tán Microservices với 3 dịch vụ độc lập phân tách rõ ràng ranh giới nghiệp vụ (Auth, Catalog, Booking), cho phép mở rộng linh hoạt theo chiều ngang (Horizontal Scaling) và bảo trì dễ dàng.")
    add_bullet_p(doc, "Áp dụng đầy đủ và thành thạo các công nghệ nền tảng cốt lõi của hệ sinh thái Spring Framework: Spring Boot 3.4, Spring Data JPA / Hibernate, Spring Security 6, Spring Web RESTful API và Spring Mail.")
    add_bullet_p(doc, "Hiện thực thành công trọn vẹn 7 chức năng nâng cao mang tính ứng dụng cao: đăng nhập Google OAuth2, xác thực JWT không trạng thái, cổng thanh toán VNPAY, gửi mail tự động qua Gmail SMTP, kết xuất hóa đơn PDF chuyên nghiệp với OpenPDF, sinh mã QR động với ZXing và tư vấn thực đơn thông minh bằng Trợ lý Trí tuệ Nhân tạo Google AI Gemini.")
    add_bullet_p(doc, "Giao diện người dùng Single Page Application React 19 hiện đại, thẩm mỹ, tải trang cực nhanh, tối ưu hóa trải nghiệm khách hàng với màn hình điều phối Bếp KDS và sơ đồ bàn ăn trực quan.")
    add_bullet_p(doc, "Hỗ trợ môi trường triển khai linh hoạt: kiểm thử nội bộ trên cơ sở dữ liệu H2 Database In-Memory cô lập và sẵn sàng triển khai thực tế trên môi trường đám mây TiDB Cloud Serverless kết hợp Vercel Hosting.")

    # 3.3 HƯỚNG PHÁT TRIỂN
    add_heading_2(doc, "3.3 HƯỚNG PHÁT TRIỂN", "ch3_3")
    add_body_p(doc, "Bên cạnh những thành quả xuất sắc đã đạt được, do giới hạn về mặt thời gian thực hiện học kỳ và nguồn lực nhóm, đề tài vẫn còn một số điểm có thể tiếp tục hoàn thiện và nâng cấp:", "a) Những hạn chế hiện tại: ")

    add_bullet_p(doc, "Cơ chế cập nhật trạng thái đơn hàng trên màn hình Bếp KDS và trạng thái bàn ăn hiện vẫn dựa trên cơ chế tải lại dữ liệu hoặc Polling định kỳ từ client, chưa triển khai luồng truyền thông thời gian thực hoàn toàn.")
    add_bullet_p(doc, "Hệ thống mới tập trung phát triển trên nền tảng Web Application (Responsive), chưa xây dựng ứng dụng di động chuyên biệt (Native Mobile App) dành riêng cho nhân viên phục vụ tại bàn.")
    add_bullet_p(doc, "Chưa hỗ trợ quản lý chuỗi nhiều nhà hàng (Multi-branch) trên cùng một phiên bản triển khai cơ sở dữ liệu.")

    add_body_p(doc, "Nhằm phát triển SmartOrder trở thành một giải pháp chuyển đổi số toàn diện và có tính thương mại hóa cao trong tương lai, nhóm dự kiến mở rộng các hướng nghiên cứu sau:", "b) Định hướng nâng cấp trong tương lai: ")

    add_bullet_p(doc, "Tích hợp giao thức truyền thông hai chiều thời gian thực WebSockets (STOMP Protocol) kết hợp hàng đợi thông điệp RabbitMQ để đồng bộ trạng thái đơn hàng tức thời giữa Bếp, Thu ngân và Khách hàng mà không cần tải lại trang.")
    add_bullet_p(doc, "Phát triển ứng dụng di động đa nền tảng bằng Flutter (Android/iOS) dành riêng cho nhân viên phục vụ, cho phép nhân viên nhận thông báo gọi món rung trên điện thoại cầm tay và quét mã kiểm tra thẻ thành viên nhanh chóng.")
    add_bullet_p(doc, "Nâng cấp kiến trúc dữ liệu hỗ trợ mô hình Đa chi nhánh (Multi-tenancy), cho phép một thương hiệu ẩm thực quản lý hàng chục cơ sở nhà hàng với thực đơn và sơ đồ bàn riêng biệt trên cùng một nền tảng điện toán đám mây.")
    add_bullet_p(doc, "Ứng dụng các thuật toán học máy (Machine Learning) và phân tích dữ liệu lớn để dự báo nhu cầu tiêu thụ món ăn theo thời tiết, ngày lễ, từ đó đưa ra khuyến nghị nhập nguyên liệu tự động cho bộ phận bếp nhằm giảm thiểu lãng phí thực phẩm.")

    # TÀI LIỆU THAM KHẢO
    doc.add_page_break()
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
        "[10] Martin Fowler, \"Microservices - A Definition of This New Architectural Term\", Martinfowler.com, 2014. [Trực tuyến]. Địa chỉ: https://martinfowler.com/articles/microservices.html"
    ]

    for ref in refs:
        p_ref = doc.add_paragraph()
        p_ref.alignment = docx.enum.text.WD_ALIGN_PARAGRAPH.JUSTIFY
        p_ref.paragraph_format.left_indent = Cm(1.0)
        p_ref.paragraph_format.first_line_indent = Cm(-1.0)
        p_ref.paragraph_format.space_before = Pt(0)
        p_ref.paragraph_format.space_after = Pt(6)
        p_ref.paragraph_format.line_spacing = 1.25
        r = p_ref.add_run(ref)
        r.font.name = "Times New Roman"
        r.font.size = Pt(11)
        r.font.color.rgb = COLOR_BLACK
