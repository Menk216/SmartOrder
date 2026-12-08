import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from report_gen.styles import (
    add_heading_1, add_heading_2, add_heading_3,
    add_body_p, add_bullet_p, add_caption_table, add_table_data
)

def build_chapter_1(doc):
    # =========================================================================
    # CHƯƠNG 1: YÊU CẦU CHỨC NĂNG
    # =========================================================================
    add_heading_1(doc, "CHƯƠNG 1: YÊU CẦU CHỨC NĂNG", "ch1")

    add_body_p(doc, "Trong bối cảnh chuyển đổi số của ngành dịch vụ ẩm thực (F&B), mô hình phục vụ truyền thống tại các nhà hàng đang bộc lộ nhiều hạn chế lớn: khách hàng mất thời gian chờ nhân viên mang thực đơn giấy, việc ghi chép thủ công dễ xảy ra nhầm lẫn món ăn, tình trạng quá tải vào khung giờ cao điểm dẫn đến trùng lặp bàn ăn, và khâu thanh toán thủ công gây ùn tắc tại quầy thu ngân. Đồ án học phần Chuyên Đề J2EE \"Hệ thống Quản lý Đặt bàn và Gọi món Trực tuyến - Nhà hàng Ẩm thực Bếp Việt (SmartOrder)\" được xây dựng nhằm giải quyết triệt để các bài toán thực tiễn nêu trên thông qua mô hình kiến trúc Microservices hiện đại trên nền tảng Java 17 / Spring Boot 3.4 kết hợp Frontend React 19 Single Page Application.")

    # 1.1 MÔ TẢ CÁC CHỨC NĂNG CỦA HỆ THỐNG
    add_heading_2(doc, "1.1 MÔ TẢ CÁC CHỨC NĂNG CỦA HỆ THỐNG", "ch1_1")
    add_body_p(doc, "Hệ thống SmartOrder phân định ranh giới chức năng rõ ràng cho 4 nhóm tác nhân (Actors) tham gia vào chu trình vận hành của nhà hàng, bao gồm: Khách vãng lai chưa đăng nhập, Khách hàng thành viên, Nhân viên vận hành (Bếp KDS & Phục vụ / Thu ngân) và Quản trị viên hệ thống (Admin).")

    # 1.1.1 Các chức năng cơ bản
    add_heading_3(doc, "1.1.1 Các chức năng cơ bản", "ch1_1_1")

    # Nhóm 1: Khách vãng lai
    add_body_p(doc, "Đối với nhóm người dùng chưa đăng nhập (Khách vãng lai):", "a) ")
    add_bullet_p(doc, "Xem trang chủ giới thiệu về không gian ẩm thực, câu chuyện văn hóa ẩm thực truyền thống Bếp Việt và hướng dẫn quy trình đặt bàn, gọi món trực tuyến.")
    add_bullet_p(doc, "Tra cứu thực đơn đầy đủ gồm 22 món ăn đặc sắc thuộc 5 phân loại ẩm thực: Khai vị, Món chính & Cơm niêu, Lẩu & Canh truyền thống, Rau xào & Đồ ăn kèm, Đồ uống & Tráng miệng.")
    add_bullet_p(doc, "Tìm kiếm món ăn theo từ khóa thời gian thực và lọc món ăn theo danh mục, mức giá và trạng thái còn món (AVAILABLE) hoặc tạm hết (OUT_OF_STOCK).")
    add_bullet_p(doc, "Tra cứu sơ đồ bàn ăn trực quan theo từng phân khu mặt bằng: Tầng 1 (Khu vực phổ thông), Tầng 2 (Khu vực gia đình), Phòng VIP riêng tư và khu vực Sân vườn, nắm bắt chính xác sức chứa và tình trạng bàn trống theo thời gian thực.")
    add_bullet_p(doc, "Quét mã QR dán tại bàn ăn bằng camera điện thoại thông minh để truy cập thẳng vào trang gọi món định danh cho số bàn tương ứng mà không bắt buộc phải tải ứng dụng di động.")
    add_bullet_p(doc, "Trò chuyện và nhận gợi ý mâm cơm gia đình cân đối dinh dưỡng và tối ưu chi phí từ Trợ lý Trí tuệ Nhân tạo AI Gemini.")
    add_bullet_p(doc, "Đăng ký tài khoản khách hàng mới hoặc đăng nhập tài khoản thành viên để hưởng đầy đủ quyền lợi lưu trữ lịch sử và theo dõi đơn hàng.")

    # Nhóm 2: Khách hàng thành viên
    add_body_p(doc, "Đối với nhóm người dùng khách hàng thành viên (Customer):", "b) ")
    add_bullet_p(doc, "Đăng nhập an toàn bằng tài khoản cục bộ (tên đăng nhập và mật khẩu được băm bảo mật BCrypt) hoặc đăng nhập nhanh 1-click qua tài khoản Google cá nhân (Google OAuth2).")
    add_bullet_p(doc, "Quản lý thông tin hồ sơ cá nhân: cập nhật họ tên, số điện thoại liên hệ, địa chỉ email nhận thông báo và ảnh đại diện.")
    add_bullet_p(doc, "Đặt bàn trước trực tuyến (Booking Online): lựa chọn thời gian dùng bữa, số lượng thực khách đi cùng (party size), lựa chọn bàn trống phù hợp trên sơ đồ và chọn trước các món ăn mong muốn thưởng thức ngay khi đến nơi.")
    add_bullet_p(doc, "Quản lý giỏ hàng trực tuyến: thêm món ăn, tùy chỉnh số lượng phần ăn, thêm ghi chú khẩu vị riêng (không cay, ít đường, không hành...) và xem tổng giá trị đơn hàng tạm tính.")
    add_bullet_p(doc, "Thanh toán trực tuyến linh hoạt: lựa chọn phương thức thanh toán chuyển khoản bảo mật qua cổng VNPAY (quét mã VNPAY-QR, thẻ ATM nội địa, Internet Banking) hoặc chọn thanh toán tiền mặt trực tiếp tại nhà hàng.")
    add_bullet_p(doc, "Tự động nhận thư điện tử xác nhận thông tin đặt bàn, mã đơn hàng định danh và chi tiết các món ăn đã gọi qua hộp thư Gmail cá nhân.")
    add_bullet_p(doc, "Tra cứu lịch sử đặt bàn và gọi món cá nhân: theo dõi trạng thái xử lý đơn hàng theo thời gian thực (PENDING, CONFIRMED, PREPARING, SERVED, COMPLETED, CANCELLED).")
    add_bullet_p(doc, "Xem chi tiết biên nhận và tải về tệp hóa đơn thanh toán điện tử định dạng PDF chuyên nghiệp có giá trị lưu trữ và đối soát.")

    # Nhóm 3: Nhân viên vận hành
    add_body_p(doc, "Đối với nhóm người dùng nhân viên vận hành (Staff - Phục vụ, Thu ngân, Bếp KDS):", "c) ")
    add_bullet_p(doc, "Đăng nhập vào phân hệ nhân viên với tài khoản định danh được cấp quyền ROLE_STAFF.")
    add_bullet_p(doc, "Màn hình điều phối Bếp KDS (Kitchen Display System): giao diện điều phối trực quan tích hợp các thẻ lọc trạng thái, hiển thị toàn bộ các món ăn được gọi theo từng đơn hàng và tự động sắp xếp theo thứ tự thời gian gọi món.")
    add_bullet_p(doc, "Nhân viên Bếp thao tác chuyển trạng thái món ăn một chạm: từ Chờ nấu (PENDING/CONFIRMED) sang Đang chế biến (PREPARING) và Hoàn thành sẵn sàng ra món (SERVED).")
    add_bullet_p(doc, "Màn hình quản lý sơ đồ bàn phục vụ: theo dõi tổng thể tình trạng tất cả các bàn trong nhà hàng (Trống - AVAILABLE, Đã đặt - RESERVED, Đang phục vụ - OCCUPIED).")
    add_bullet_p(doc, "Tiếp nhận thực khách đến nhận bàn (Check-in), đối soát mã đơn đặt trước và chuyển trạng thái bàn ăn sang Đang phục vụ.")
    add_bullet_p(doc, "Hỗ trợ khách hàng đổi vị trí bàn ăn sang bàn trống khác cùng khu vực khi có nhu cầu phát sinh mà vẫn giữ nguyên thông tin đơn gọi món hiện tại.")
    add_bullet_p(doc, "Thu ngân tiếp nhận và xác nhận thanh toán tiền mặt tại quầy, cập nhật trạng thái thanh toán đơn hàng sang Đã thanh toán (PAID) và in hóa đơn cho khách.")
    add_bullet_p(doc, "Thao tác kết thúc ca phục vụ bàn và giải phóng bàn ăn về trạng thái Trống (AVAILABLE) sẵn sàng đón lượt khách tiếp theo.")

    # Nhóm 4: Quản trị viên hệ thống
    add_body_p(doc, "Đối với nhóm người dùng quản trị viên hệ thống (Admin):", "d) ")
    add_bullet_p(doc, "Đăng nhập vào phân hệ quản trị với tài khoản quyền lực tối cao ROLE_ADMIN.")
    add_bullet_p(doc, "Quản lý danh mục ẩm thực và toàn bộ thực đơn 22 món ăn: thêm món mới, cập nhật giá bán, mô tả, danh mục và chuyển đổi trạng thái kinh doanh của món ăn.")
    add_bullet_p(doc, "Tải tệp hình ảnh món ăn trực tiếp lên nền tảng đám mây Cloudinary thông qua API, nhận lại đường dẫn ảnh tĩnh tối ưu tự động.")
    add_bullet_p(doc, "Quản trị cơ sở vật chất bàn ăn: thêm bàn mới, chỉnh sửa số hiệu bàn, sức chứa khách, khu vực phân bổ (Tầng 1, Tầng 2, Phòng VIP, Sân vườn) và tình trạng kích hoạt.")
    add_bullet_p(doc, "Hệ thống tự động sinh mã QR hai chiều chất lượng cao định dạng PNG cho từng bàn ăn bằng thư viện ZXing, cho phép tải về hàng loạt để in ấn và dán tại bàn.")
    add_bullet_p(doc, "Quản lý danh sách người dùng hệ thống: tra cứu thông tin khách hàng, nhân viên, kích hoạt hoặc vô hiệu hóa tài khoản vi phạm chính sách.")
    add_bullet_p(doc, "Báo cáo và thống kê kinh doanh: theo dõi doanh thu thời gian thực, tổng số lượng đơn đặt bàn, tỷ lệ lấp đầy bàn ăn và biểu đồ xếp hạng các món ăn bán chạy nhất.")

    # 1.1.2 Các chức năng nâng cao
    add_heading_3(doc, "1.1.2 Các chức năng nâng cao", "ch1_1_2")
    add_body_p(doc, "Nhằm khẳng định chiều sâu kỹ thuật của đồ án học phần Chuyên Đề J2EE và đáp ứng trọn vẹn các tiêu chí đánh giá xuất sắc của môn học, hệ thống SmartOrder đã hiện thực thành công 7 phân hệ chức năng nâng cao mang tính thực tiễn và đột phá cao:")

    add_bullet_p(doc, "Hệ thống ứng dụng mô hình ngôn ngữ lớn Google AI Gemini (Interactions API / REST API) để tự động hóa khâu tư vấn ẩm thực. Thuật toán phân tích số lượng người ăn, mức ngân sách tối đa và các yêu cầu khẩu vị đặc thù (thích cá kho tộ, không ăn cay, có người già, ăn chay...) để lựa chọn mâm cơm hoàn chỉnh từ 22 món ăn trong thực đơn, đảm bảo cân bằng giữa món chính, món xào, món canh và đồ uống, đồng thời cung cấp nút 1-click thêm toàn bộ mâm cơm vào giỏ hàng.", "1. Trợ lý Trí tuệ Nhân tạo AI Gemini tư vấn mâm cơm Bếp Việt: ")

    add_bullet_p(doc, "Kiến trúc bảo mật triển khai Spring Security 6 với cơ chế xác thực phân quyền không trạng thái (Stateless). Toàn bộ phiên làm việc của người dùng được xác thực bằng JSON Web Token (JWT) mang chữ ký số thuật toán HMAC-SHA256, kiểm tra hợp lệ tại tầng Filter chuỗi bảo mật. Hệ thống đồng thời tích hợp cơ chế đăng nhập nhanh một chạm bằng Google OAuth2 Identity, tự động đồng bộ hồ sơ người dùng mà không cần đăng ký thủ công.", "2. Xác thực và phân quyền không trạng thái với Spring Security, JWT và Google OAuth2: ")

    add_bullet_p(doc, "Hệ thống kết nối trực tiếp với cổng thanh toán điện tử quốc gia VNPAY Sandbox. Mọi yêu cầu tạo giao dịch thanh toán đều được mã hóa và tạo chữ ký số bảo mật bằng thuật toán HMAC-SHA512 với bí mật chia sẻ (Checksum Secret). Backend xử lý hoàn hảo cơ chế phản hồi kết quả kép: tiếp nhận kết quả trả về tức thời từ trình duyệt (Return URL) và cơ chế gọi ngầm Server-to-Server (Instant Payment Notification - IPN) nhằm đảm bảo tính toàn vẹn dữ liệu ngay cả khi mạng phía client bị ngắt quãng.", "3. Thanh toán trực tuyến tích hợp cổng VNPAY với cơ chế chữ ký số HMAC-SHA512 và IPN: ")

    add_bullet_p(doc, "Module gửi thư điện tử sử dụng Spring Boot Starter Mail kết nối máy chủ gửi thư Gmail SMTP thông qua giao thức TLS mã hóa an toàn. Khi khách hàng hoàn tất đặt bàn hoặc gọi món, hệ thống tự động soạn thảo và phát đi email định dạng HTML chuyên nghiệp chứa đầy đủ thông tin đơn hàng, số bàn, danh sách món và tổng tiền thanh toán.", "4. Hệ thống tự động gửi hóa đơn xác nhận và thông báo qua Gmail SMTP: ")

    add_bullet_p(doc, "Sử dụng thư viện OpenPDF (chuẩn kế thừa iText mã nguồn mở) để sinh hóa đơn điện tử động từ dữ liệu đơn hàng trong cơ sở dữ liệu. Tệp PDF được định dạng chuẩn hóa theo mẫu phiếu thu thương mại: logo thương hiệu, thông tin khách hàng, số bàn, bảng chi tiết từng món ăn (đơn giá, số lượng, thành tiền), mã định danh giao dịch và mã vạch đối soát.", "5. Tạo và xuất hóa đơn thanh toán định dạng PDF động chuyên nghiệp với OpenPDF: ")

    add_bullet_p(doc, "Tích hợp thư viện xử lý hình ảnh mã vạch ZXing (Zebra Crossing) để tự động sinh mã QR ma trận điểm 300x300 pixel cho từng bàn ăn. URL được mã hóa trong QR chứa định danh bàn, cho phép khách hàng tại nhà hàng chỉ cần đưa camera điện thoại quét mã là truy cập thẳng vào giao diện gọi món tại bàn mà không cần nhập thủ công.", "6. Tự động sinh mã QR động cho từng bàn ăn với thư viện ZXing: ")

    add_bullet_p(doc, "Tách biệt hoàn toàn việc lưu trữ tệp tĩnh ra khỏi máy chủ ứng dụng bằng cách tích hợp trực tiếp Cloudinary Media Cloud API. Khi quản trị viên tải ảnh món ăn lên giao diện, Backend tiếp nhận luồng dữ liệu nhị phân (MultipartFile), truyền tải lên Cloudinary và lưu trữ đường dẫn ảnh CDN bảo mật HTTPS vào cơ sở dữ liệu, đảm bảo tốc độ tải trang cực nhanh.", "7. Quản lý và tối ưu hóa hình ảnh món ăn trên nền tảng đám mây Cloudinary: ")

    # 1.2 CÁC YÊU CẦU PHI CHỨC NĂNG
    add_heading_2(doc, "1.2 CÁC YÊU CẦU PHI CHỨC NĂNG CỦA HỆ THỐNG", "ch1_2")
    add_body_p(doc, "Bên cạnh các yêu cầu chức năng nghiệp vụ, hệ thống SmartOrder được thiết kế tuân thủ nghiêm ngặt các tiêu chuẩn kỹ thuật phần mềm doanh nghiệp:")

    add_bullet_p(doc, "Thời gian phản hồi (Latency) đối với các API truy vấn thực đơn và sơ đồ bàn ăn đạt dưới 200ms. Giao diện người dùng Single Page Application phản hồi mượt mà dưới 100ms cho các thao tác chuyển trang và lọc dữ liệu.", "a) Hiệu năng và thời gian phản hồi: ")
    add_bullet_p(doc, "Kiến trúc Microservices cho phép từng dịch vụ thành phần (Auth, Catalog, Booking) có thể hoạt động độc lập. Khi một dịch vụ gặp sự cố hoặc cần bảo trì nâng cấp, các dịch vụ còn lại vẫn duy trì khả năng phục vụ người dùng mà không làm gián đoạn toàn bộ hệ thống.", "b) Tính sẵn sàng và khả năng chịu tải: ")
    add_bullet_p(doc, "Mọi mật khẩu người dùng đều được băm bảo mật một chiều với muối ngẫu nhiên bằng BCrypt. Mọi luồng API nhạy cảm đều được bảo vệ bởi bộ lọc JWT Filter và cơ chế kiểm soát truy cập dựa trên vai trò (RBAC). Hệ thống thiết lập chính sách chia sẻ tài nguyên nguồn gốc (CORS) chặt chẽ giữa tên miền Frontend và Backend.", "c) Tính bảo mật và toàn vẹn dữ liệu: ")
    add_bullet_p(doc, "Mã nguồn tuân thủ nguyên lý thiết kế phân tầng rõ ràng (Layered Clean Architecture). Cơ sở dữ liệu hỗ trợ chuyển đổi linh hoạt không cần sửa mã nguồn giữa H2 Database (cho môi trường kiểm thử/phát triển cục bộ) và TiDB Cloud Serverless (cho môi trường triển khai thực tế trên Internet).", "d) Khả năng mở rộng và bảo trì: ")

    # Bảng tóm tắt yêu cầu chức năng
    add_caption_table(doc, "Bảng 1.1: Bảng tổng hợp phân loại yêu cầu chức năng hệ thống SmartOrder")
    req_headers = ["STT", "Nhóm tác nhân", "Phân loại yêu cầu", "Chức năng nghiệp vụ cốt lõi"]
    req_data = [
        ["1", "Khách vãng lai", "Cơ bản", "Xem giới thiệu, xem thực đơn 22 món, tra cứu sơ đồ bàn, quét QR tại bàn, tư vấn AI, đăng ký tài khoản"],
        ["2", "Khách thành viên", "Cơ bản & Nâng cao", "Đăng nhập JWT / Google OAuth2, đặt bàn trước, chọn món, giỏ hàng, thanh toán VNPAY, nhận email, tải hóa đơn PDF"],
        ["3", "Nhân viên Bếp", "Cơ bản", "Màn hình điều phối Bếp KDS, cập nhật trạng thái chế biến món ăn thời gian thực (Chờ nấu -> Đang nấu -> Ra món)"],
        ["4", "Nhân viên Phục vụ", "Cơ bản", "Quản lý sơ đồ bàn, check-in đón khách, chuyển đổi bàn ăn, giải phóng bàn ăn khi khách hoàn tất dùng bữa"],
        ["5", "Nhân viên Thu ngân", "Cơ bản", "Xác nhận thanh toán tiền mặt tại quầy, cập nhật trạng thái đơn hàng sang PAID, in hóa đơn thanh toán"],
        ["6", "Quản trị viên (Admin)", "Cơ bản & Nâng cao", "Quản lý thực đơn và danh mục món, upload ảnh Cloudinary, quản lý bàn ăn, tạo và tải mã QR ZXing, thống kê doanh thu"]
    ]
    add_table_data(doc, req_headers, req_data, [Cm(1.2), Cm(3.2), Cm(3.2), Cm(8.4)])
