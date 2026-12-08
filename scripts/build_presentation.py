import os
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE

# ==============================================================================
# DESIGN SYSTEM CONSTANTS (Neo-Brutalism Pastel)
# ==============================================================================
SLIDE_W = Inches(13.333)
SLIDE_H = Inches(7.500)

FONT_FAMILY = "Be Vietnam Pro"

C_BG       = RGBColor(0xFC, 0xF6, 0xE8)  # #FCF6E8 Warm Cream
C_INK      = RGBColor(0x14, 0x14, 0x14)  # #141414 Ink Black
C_WHITE    = RGBColor(0xFF, 0xFF, 0xFF)  # #FFFFFF White
C_MUTED    = RGBColor(0x69, 0x69, 0x69)  # #696969 Muted Gray

C_SAGE     = RGBColor(0xD3, 0xE3, 0xD6)  # #D3E3D6 Sage Green
C_PEACH    = RGBColor(0xFD, 0xBC, 0x96)  # #FDBC96 Apricot Peach
C_ROSE     = RGBColor(0xEF, 0xC4, 0xB9)  # #EFC4B9 Blush Rose
C_LAVENDER = RGBColor(0xDA, 0xC2, 0xCF)  # #DAC2CF Dusty Lavender
C_TAUPE    = RGBColor(0xDB, 0xCF, 0xC3)  # #DBCFC3 Warm Taupe

FOOTER_TEXT = "Đồ án Chuyên đề J2EE • SmartOrder: Hệ thống Đặt bàn & Gọi món Nhà hàng Bếp Việt"
TOTAL_SLIDES = 7


def set_no_line(shape):
    shape.line.fill.background()


def add_rect(slide, left, top, w, h, fill_color, line_color=None, line_pt=1.8, rounded=False, radius=0.06):
    st = MSO_SHAPE.ROUNDED_RECTANGLE if rounded else MSO_SHAPE.RECTANGLE
    sh = slide.shapes.add_shape(st, Inches(left), Inches(top), Inches(w), Inches(h))
    sh.fill.solid()
    sh.fill.fore_color.rgb = fill_color
    if line_color is not None:
        sh.line.color.rgb = line_color
        sh.line.width = Pt(line_pt)
    else:
        set_no_line(sh)
    if rounded and len(sh.adjustments) > 0:
        sh.adjustments[0] = radius
    sh.shadow.inherit = False
    return sh


def add_shadow_card(slide, left, top, w, h, fill_color, line_pt=1.8, rounded=True, radius=0.04, offset=0.07):
    add_rect(slide, left + offset, top + offset, w, h, C_INK, line_color=None, rounded=rounded, radius=radius)
    return add_rect(slide, left, top, w, h, fill_color, line_color=C_INK, line_pt=line_pt, rounded=rounded, radius=radius)


def add_pill(slide, left, top, w, h, text, fill_color, font_size=9.5, bold=True, radius=0.35):
    sh = add_rect(slide, left, top, w, h, fill_color, line_color=C_INK, line_pt=1.5, rounded=True, radius=radius)
    tf = sh.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = MSO_ANCHOR.MIDDLE
    tf.margin_left = Inches(0.08)
    tf.margin_right = Inches(0.08)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    p = tf.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    r = p.add_run()
    r.text = text
    r.font.name = FONT_FAMILY
    r.font.size = Pt(font_size)
    r.font.bold = bold
    r.font.color.rgb = C_INK
    return sh


def add_textbox(slide, left, top, w, h, vertical_anchor=MSO_ANCHOR.TOP):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = vertical_anchor
    tf.margin_left = Inches(0.02)
    tf.margin_right = Inches(0.02)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    return tb, tf


def add_para(tf, text, size=10.5, bold=False, color=C_INK, align=PP_ALIGN.LEFT, space_after=4, line_spacing=1.18, first=False):
    p = tf.paragraphs[0] if first else tf.add_paragraph()
    p.alignment = align
    p.space_after = Pt(space_after)
    p.line_spacing = line_spacing
    r = p.add_run()
    r.text = text
    r.font.name = FONT_FAMILY
    r.font.size = Pt(size)
    r.font.bold = bold
    r.font.color.rgb = color
    return p


def add_kv_para(tf, key_text, val_text, size=9.5, key_color=C_INK, val_color=C_MUTED, space_after=5, line_spacing=1.15, first=False):
    p = tf.paragraphs[0] if first else tf.add_paragraph()
    p.alignment = PP_ALIGN.LEFT
    p.space_after = Pt(space_after)
    p.line_spacing = line_spacing
    rk = p.add_run()
    rk.text = key_text
    rk.font.name = FONT_FAMILY
    rk.font.size = Pt(size)
    rk.font.bold = True
    rk.font.color.rgb = key_color
    rv = p.add_run()
    rv.text = val_text
    rv.font.name = FONT_FAMILY
    rv.font.size = Pt(size)
    rv.font.bold = False
    rv.font.color.rgb = val_color
    return p


def add_base_chrome(slide, slide_num, badge_text=None, badge_color=C_TAUPE, title_text=None, subtitle_text=None):
    add_rect(slide, 0, 0, 13.333, 7.5, C_BG, line_color=None, rounded=False)

    if badge_text:
        w_badge = max(1.80, len(badge_text) * 0.105 + 0.45)
        add_pill(slide, 0.80, 0.42, w_badge, 0.35, badge_text, badge_color, font_size=9.5, bold=True)
    if title_text:
        _, tf_t = add_textbox(slide, 0.80, 0.86, 11.73, 0.65)
        add_para(tf_t, title_text, size=22.5, bold=True, color=C_INK, space_after=0, first=True)
    if subtitle_text:
        _, tf_s = add_textbox(slide, 0.80, 1.52, 11.73, 0.40)
        add_para(tf_s, subtitle_text, size=11.0, bold=False, color=C_MUTED, space_after=0, first=True)

    add_rect(slide, 0.80, 6.95, 11.73, 0.015, C_INK, line_color=None, rounded=False)
    _, tf_f = add_textbox(slide, 0.80, 7.04, 10.50, 0.30)
    add_para(tf_f, FOOTER_TEXT, size=9.5, bold=False, color=C_MUTED, space_after=0, first=True)
    add_pill(slide, 11.63, 7.02, 0.90, 0.30, f"{slide_num:02d} / {TOTAL_SLIDES:02d}", C_TAUPE, font_size=9.0, bold=True)


def add_window_mockup(slide, left, top, w, h, title, bar_color=C_SAGE):
    add_rect(slide, left + 0.07, top + 0.07, w, h, C_INK, line_color=None, rounded=False)
    add_rect(slide, left, top, w, h, C_WHITE, line_color=C_INK, line_pt=1.8, rounded=False)
    bar_h = 0.40
    add_rect(slide, left, top, w, bar_h, bar_color, line_color=C_INK, line_pt=1.8, rounded=False)
    _, tf_l = add_textbox(slide, left + 0.16, top + 0.05, w - 1.25, 0.30, MSO_ANCHOR.MIDDLE)
    add_para(tf_l, title, size=10.0, bold=True, color=C_INK, space_after=0, first=True)
    _, tf_r = add_textbox(slide, left + w - 1.10, top + 0.05, 0.95, 0.30, MSO_ANCHOR.MIDDLE)
    add_para(tf_r, "—  □  ✕", size=10.0, bold=True, color=C_INK, align=PP_ALIGN.RIGHT, space_after=0, first=True)


def build_slides(output_path="Bao_cao_SmartOrder.pptx"):
    prs = Presentation()
    prs.slide_width = SLIDE_W
    prs.slide_height = SLIDE_H
    blank_layout = prs.slide_layouts[6]

    # ==========================================================================
    # SLIDE 01: TRANG BÌA (WINDOW MOCKUP)
    # ==========================================================================
    s1 = prs.slides.add_slide(blank_layout)
    add_base_chrome(s1, 1)
    add_window_mockup(s1, 1.55, 1.00, 10.23, 5.45, "Đồ án Chuyên đề J2EE // Trường Đại học Sài Gòn", bar_color=C_SAGE)

    _, tf = add_textbox(s1, 1.95, 1.65, 9.43, 3.30)
    add_para(tf, "BÁO CÁO BẢO VỆ ĐỒ ÁN • GVHD: THẦY NGUYỄN THANH PHƯỚC", size=10.5, bold=True, color=C_MUTED, align=PP_ALIGN.CENTER, space_after=12, first=True)
    add_para(tf, "Hệ Thống Đặt Bàn & Gọi Món", size=30.0, bold=True, color=C_INK, align=PP_ALIGN.CENTER, space_after=2)
    add_para(tf, "Trực Tuyến SmartOrder", size=30.0, bold=True, color=C_INK, align=PP_ALIGN.CENTER, space_after=14)
    add_para(tf, "Nhà Hàng Ẩm Thực Bếp Việt — Kiến Trúc Microservices Với Spring Boot 3.4 & React 19", size=12.0, bold=False, color=C_MUTED, align=PP_ALIGN.CENTER, space_after=6)

    add_pill(s1, 1.95, 5.15, 2.95, 0.56, "Đinh Phúc Thịnh (33.3%)\nMSSV: 3122560072 • Nhóm trưởng", C_ROSE, font_size=9.5, bold=True, radius=0.20)
    add_pill(s1, 5.19, 5.15, 2.95, 0.56, "Trịnh Thế Mạnh (33.3%)\nMSSV: 3123410211 • Thành viên", C_PEACH, font_size=9.5, bold=True, radius=0.20)
    add_pill(s1, 8.43, 5.15, 2.95, 0.56, "Nguyễn Hoàng Sang (33.3%)\nMSSV: 3122410356 • Thành viên", C_LAVENDER, font_size=9.5, bold=True, radius=0.20)

    # ==========================================================================
    # SLIDE 02: GIỚI THIỆU DỰ ÁN & Ý NGHĨA THỰC TIỄN
    # ==========================================================================
    s2 = prs.slides.add_slide(blank_layout)
    add_base_chrome(
        s2, 2, "GIỚI THIỆU & Ý NGHĨA", C_SAGE,
        "Bài toán thực tế & Ý nghĩa của dự án SmartOrder",
        "Số hóa toàn trình quy trình phục vụ tại Nhà hàng Bếp Việt, kết nối trực tiếp Thực khách - Bếp - Thu ngân - Quản lý"
    )
    add_shadow_card(s2, 0.80, 2.10, 5.70, 4.60, C_ROSE, radius=0.04)
    add_pill(s2, 1.10, 2.30, 3.50, 0.35, "MÔ HÌNH TRUYỀN THỐNG (ĐIỂM NGHẼN)", C_WHITE, font_size=9.5)
    _, tf_l2 = add_textbox(s2, 1.10, 2.82, 5.10, 3.70)
    left_items = [
        ("✕  Chờ đợi thực đơn & ghi tay dễ nhầm lẫn", "Khách chờ nhân viên phục vụ giờ cao điểm, dễ sai số lượng, thiếu ghi chú khẩu vị hoặc nhầm đơn giá."),
        ("✕  Trùng lặp đặt bàn, mất kiểm soát bàn trống", "Không có trạng thái bàn thời gian thực dẫn tới nhận trùng khách cùng khung giờ hoặc bỏ trống bàn lãng phí."),
        ("✕  Ùn tắc khâu thanh toán tại quầy thu ngân", "Phụ thuộc thanh toán tiền mặt và viết hóa đơn thủ công gây chậm trễ khi nhiều bàn thanh toán cùng lúc."),
        ("✕  Thiếu số liệu điều hành & món bán chạy", "Quản lý không nắm được doanh thu theo ngày/tháng hay món ăn được ưa chuộng để điều phối bếp.")
    ]
    for i, (ht, desc) in enumerate(left_items):
        add_para(tf_l2, ht, size=10.5, bold=True, color=C_INK, space_after=2, first=(i == 0))
        add_para(tf_l2, desc, size=9.2, bold=False, color=C_INK, space_after=8)

    add_shadow_card(s2, 6.83, 2.10, 5.70, 4.60, C_SAGE, radius=0.04)
    add_pill(s2, 7.13, 2.30, 3.50, 0.35, "GIẢI PHÁP SMARTORDER (Ý NGHĨA)", C_WHITE, font_size=9.5)
    _, tf_r2 = add_textbox(s2, 7.13, 2.82, 5.10, 3.70)
    right_items = [
        ("✓  Gọi món tức thì bằng QR Code tại bàn", "Khách quét mã QR tại bàn (/table/T01) để xem thực đơn trực quan và gửi đơn thẳng xuống màn hình Bếp."),
        ("✓  Đặt bàn trước kèm khóa chống trùng", "Khách chọn tầng/khu vực, giờ ăn, đặt trước món; Backend khóa bàn theo khung giờ tránh xung đột."),
        ("✓  Thanh toán VNPAY & Hóa đơn PDF tự động", "Hỗ trợ thanh toán trực tuyến HMAC-SHA512, tự động gửi Email xác nhận và cho phép tải hóa đơn PDF."),
        ("✓  Trợ lý AI Gemini & Thống kê thời gian thực", "Gợi ý mâm cơm gia đình theo ngân sách, hỗ trợ nhân viên điều phối KDS và thống kê doanh thu Admin.")
    ]
    for i, (ht, desc) in enumerate(right_items):
        add_para(tf_r2, ht, size=10.5, bold=True, color=C_INK, space_after=2, first=(i == 0))
        add_para(tf_r2, desc, size=9.2, bold=False, color=C_INK, space_after=8)

    # ==========================================================================
    # SLIDE 03: THIẾT KẾ HỆ THỐNG SPRING BOOT 3 (KHÔNG BIỂU ĐỒ/ERD)
    # ==========================================================================
    s3 = prs.slides.add_slide(blank_layout)
    add_base_chrome(
        s3, 3, "KIẾN TRÚC SPRING BOOT 3", C_PEACH,
        "Thiết kế hệ thống: Thành phần, Lý do tồn tại & Liên kết",
        "Frontend React 19 giao tiếp REST API + JWT Stateless với 3 Microservices Spring Boot 3.4 độc lập"
    )

    # Thanh liên kết tổng thể phía trên (3 khối thẻ gọn gàng thay thế biểu đồ nặng nề)
    flow_boxes = [
        (0.80, 3.30, "FRONTEND SPA (React 19 + TS)\nAxios gắn JWT Bearer Token tới 3 cổng", C_WHITE),
        (4.62, 4.10, "3 SPRING BOOT 3 MICROSERVICES\nLiên kết bằng JWT HS256 & RestClient nội bộ", C_PEACH),
        (9.24, 3.29, "DỮ LIỆU & TÍCH HỢP NGOÀI\nH2 / TiDB SSL • VNPAY • Cloudinary • Gemini • Mail", C_SAGE)
    ]
    for bx, bw, btxt, bcol in flow_boxes:
        add_shadow_card(s3, bx, 2.04, bw, 0.66, bcol, line_pt=1.6, radius=0.14, offset=0.05)
        _, tf_fb = add_textbox(s3, bx + 0.10, 2.08, bw - 0.20, 0.58, MSO_ANCHOR.MIDDLE)
        lines = btxt.split("\n")
        add_para(tf_fb, lines[0], size=9.5, bold=True, color=C_INK, align=PP_ALIGN.CENTER, space_after=1, line_spacing=1.05, first=True)
        add_para(tf_fb, lines[1], size=8.4, bold=False, color=C_INK, align=PP_ALIGN.CENTER, space_after=0, line_spacing=1.05)

    for ax in (4.14, 8.76):
        _, tf_arr = add_textbox(s3, ax, 2.15, 0.44, 0.44, MSO_ANCHOR.MIDDLE)
        add_para(tf_arr, "⇄", size=18.0, bold=True, color=C_INK, align=PP_ALIGN.CENTER, space_after=0, first=True)

    # 3 Cột chi tiết thành phần Spring Boot 3
    svc_cols = [
        ("8081 // AUTH-USER-SERVICE", C_LAVENDER, [
            ("• Lý do tồn tại:", " Cô lập toàn bộ nghiệp vụ định danh và bảo mật nhạy cảm ra khỏi dữ liệu kinh doanh, tránh lặp lại logic xác thực."),
            ("• Thành phần chính:", " SecurityConfig (Security 6), JwtService, AuthController, AdminUserController, GoogleTokenVerifierServiceImpl."),
            ("• Liên kết hệ thống:", " Cấp phát JWT chứa Role (CUSTOMER / STAFF / ADMIN) để :8082 và :8083 tự giải mã Stateless không cần gọi DB User.")
        ]),
        ("8082 // CATALOG-TABLE-SERVICE", C_SAGE, [
            ("• Lý do tồn tại:", " Quản lý nhóm dữ liệu đọc nhiều - ít ghi (22 món ăn, 10 bàn ăn) và gánh các tích hợp đa phương tiện nặng."),
            ("• Thành phần chính:", " Public/Admin Menu & Table Controllers, CloudinaryService, QrCodeGeneratorService (ZXing), AiRecommendationService."),
            ("• Liên kết hệ thống:", " Mở InternalTableController nhận lệnh đổi trạng thái bàn (AVAILABLE / RESERVED / OCCUPIED) từ Booking.")
        ]),
        ("8083 // BOOKING-ORDER-SERVICE", C_PEACH, [
            ("• Lý do tồn tại:", " Xử lý giao dịch lõi biến động liên tục, đảm bảo toàn vẹn đơn hàng, khóa chống trùng bàn và bảo mật thanh toán."),
            ("• Thành phần chính:", " BookingOrderService, TableReservationLock, VnPayService (HMAC-SHA512), PdfInvoiceService, EmailService, StatisticsService."),
            ("• Liên kết hệ thống:", " Dùng CatalogTableClient (RestClient) kèm Internal-Token gọi sang :8082 lấy giá gốc, chống giả mạo giá.")
        ])
    ]
    for idx, (head_t, col_c, items) in enumerate(svc_cols):
        lx = 0.80 + idx * 4.00
        add_shadow_card(s3, lx, 2.92, 3.73, 3.85, col_c, radius=0.05)
        add_rect(s3, lx + 0.15, 3.60, 3.43, 3.03, C_WHITE, line_color=C_INK, line_pt=1.5, rounded=True, radius=0.05)
        _, tf_h = add_textbox(s3, lx + 0.18, 3.00, 3.37, 0.52, MSO_ANCHOR.MIDDLE)
        add_para(tf_h, head_t, size=10.8, bold=True, color=C_INK, space_after=0, first=True)
        _, tf_c = add_textbox(s3, lx + 0.27, 3.70, 3.19, 2.86)
        for i, (k, v) in enumerate(items):
            add_kv_para(tf_c, k, v, size=8.9, space_after=6, line_spacing=1.13, first=(i == 0))

    # ==========================================================================
    # SLIDE 04: CÔNG NGHỆ SỬ DỤNG & ĐÁNH GIÁ ĐƯỢC / CHƯA ĐƯỢC
    # ==========================================================================
    s4 = prs.slides.add_slide(blank_layout)
    add_base_chrome(
        s4, 4, "CÔNG NGHỆ & ĐÁNH GIÁ", C_LAVENDER,
        "Công nghệ sử dụng: Điểm đã giải quyết & Hạn chế thực tế",
        "Đánh giá trung thực tác dụng cải thiện của từng công nghệ và những điểm còn chưa làm được"
    )
    add_shadow_card(s4, 0.80, 2.10, 5.70, 4.60, C_SAGE, radius=0.04)
    add_pill(s4, 1.10, 2.30, 3.70, 0.35, "ĐÃ GIẢI QUYẾT & CẢI THIỆN ĐƯỢC", C_WHITE, font_size=9.5)
    _, tf_l4 = add_textbox(s4, 1.10, 2.82, 5.10, 3.70)
    ok_list = [
        ("✓  Spring Boot 3.4 + Security 6 + JWT + Google OAuth2", "Tách 3 service độc lập, phân quyền RBAC chặt chẽ, đăng nhập nhanh và xác thực Stateless an toàn."),
        ("✓  VNPAY (HMAC-SHA512), OpenPDF & Gmail SMTP", "Tự động hóa thanh toán trực tuyến, đối soát chữ ký số, xuất hóa đơn PDF và gửi mail xác nhận."),
        ("✓  Cloudinary CDN, ZXing QR & Google AI Gemini", "Giảm tải lưu ảnh trên server, gọi món qua QR tại bàn và AI tư vấn mâm cơm (có fallback nội bộ)."),
        ("✓  React 19 + TypeScript + 16 bộ Unit Test JUnit 5", "Giao diện SPA mượt mà đa thiết bị, chống đặt trùng bàn với TableReservationLock và kiểm thử bài bản.")
    ]
    for i, (ht, desc) in enumerate(ok_list):
        add_para(tf_l4, ht, size=10.0, bold=True, color=C_INK, space_after=2, first=(i == 0))
        add_para(tf_l4, desc, size=9.0, bold=False, color=C_INK, space_after=8)

    add_shadow_card(s4, 6.83, 2.10, 5.70, 4.60, C_ROSE, radius=0.04)
    add_pill(s4, 7.13, 2.30, 3.70, 0.35, "CHƯA GIẢI QUYẾT ĐƯỢC (HẠN CHẾ)", C_WHITE, font_size=9.5)
    _, tf_r4 = add_textbox(s4, 7.13, 2.82, 5.10, 3.70)
    no_list = [
        ("✕  Chưa có Push thời gian thực (WebSocket / RabbitMQ)", "Màn hình Bếp KDS và Sơ đồ bàn hiện cập nhật theo thao tác tải lại/làm mới, chưa đẩy thông báo tức thì."),
        ("✕  Thiếu API Gateway tập trung & Redis Cache", "Frontend gọi trực tiếp 3 URL service riêng lẻ; các truy vấn thực đơn chưa qua tầng đệm Redis."),
        ("✕  Dữ liệu mẫu mới ở quy mô demo", "Số lượng tài khoản (5) và bàn ăn (10) vừa đủ trình diễn chức năng, chưa sinh dữ liệu lớn để đo tải (stress test)."),
        ("✕  Chưa hỗ trợ đa chi nhánh & Native Mobile App", "Hệ thống mới phục vụ 1 cơ sở nhà hàng trên Web Responsive, chưa phát triển app di động riêng cho phục vụ.")
    ]
    for i, (ht, desc) in enumerate(no_list):
        add_para(tf_r4, ht, size=10.0, bold=True, color=C_INK, space_after=2, first=(i == 0))
        add_para(tf_r4, desc, size=9.0, bold=False, color=C_INK, space_after=8)

    # ==========================================================================
    # SLIDE 05: PHÂN CÔNG ĐỒNG ĐỀU 33.3% / THÀNH VIÊN
    # ==========================================================================
    s5 = prs.slides.add_slide(blank_layout)
    add_base_chrome(
        s5, 5, "PHÂN CÔNG 33.3%", C_LAVENDER,
        "Phân chia công việc đồng đều cho 3 thành viên (33.3% / người)",
        "Cân bằng khối lượng mã nguồn Spring Boot 3 Backend, React 19 Frontend và sẵn sàng chỉ code trực tiếp khi vấn đáp"
    )
    members = [
        ("Đinh Phúc Thịnh (33.3%)", "Nhóm trưởng • MSSV: 3122560072", C_ROSE, [
            ("• Spring Boot 3 (booking-order-service):", " BookingOrderController, StaffOrderController, PaymentController, BookingOrderService, VnPayService (HMAC-SHA512), CatalogTableClient, InternalTokenProvider, TableReservationLock."),
            ("• JUnit 5 Tests:", " BookingOrderServiceTest, VnPayServiceTest, StaffOrderControllerTest."),
            ("• Frontend React 19:", " BookingAndOrderPage, QrTableOrderPage, StaffOrderKitchenPage, VnPayReturnPage, CartDrawer, useCartStore.")
        ]),
        ("Trịnh Thế Mạnh (33.3%)", "Thành viên • MSSV: 3123410211", C_SAGE, [
            ("• Spring Boot 3 (catalog-table-service):", " Toàn bộ cổng 8082: Public/Admin/Staff/Internal Controllers, MenuService, DiningTableService, CloudinaryService, QrCodeGeneratorService (ZXing), AiRecommendationService, DataInitializer."),
            ("• JUnit 5 Tests:", " CatalogPublicServiceTest, AdminCatalogControllerTest, AiRecommendationServiceTest."),
            ("• Frontend React 19:", " HomePage, PublicMenuPage, TableLookupPage, AiFoodAssistantModal, AdminMenuManagementPage, AdminTableQrPage, StaffTableManagementPage.")
        ]),
        ("Nguyễn Hoàng Sang (33.3%)", "Thành viên • MSSV: 3122410356", C_LAVENDER, [
            ("• Spring Boot 3 (auth-user-service + Báo cáo):", " Toàn bộ cổng 8081 (SecurityConfig, JwtService, AuthService, GoogleTokenVerifierServiceImpl, AdminUserController) + PdfInvoiceService, EmailNotificationService, StatisticsService."),
            ("• JUnit 5 Tests:", " AuthServiceTest, GoogleTokenVerifierServiceImplTest, PdfInvoiceServiceTest, StatisticsServiceTest."),
            ("• Frontend React 19:", " LoginPage, RegisterPage, MyOrdersHistoryPage, InvoicePreviewModal, AdminUsersPage, AdminRevenueStatsPage, RoleGuard, client.ts.")
        ])
    ]
    for idx, (m_name, m_role, col_c, bullets) in enumerate(members):
        lx = 0.80 + idx * 4.00
        add_shadow_card(s5, lx, 2.10, 3.73, 4.60, col_c, radius=0.05)
        add_rect(s5, lx + 0.15, 2.90, 3.43, 3.65, C_WHITE, line_color=C_INK, line_pt=1.5, rounded=True, radius=0.05)
        _, tf_h = add_textbox(s5, lx + 0.20, 2.18, 3.33, 0.65, MSO_ANCHOR.MIDDLE)
        add_para(tf_h, m_name, size=12.0, bold=True, color=C_INK, space_after=1, first=True)
        add_para(tf_h, m_role, size=9.0, bold=True, color=C_MUTED, space_after=0)
        _, tf_b = add_textbox(s5, lx + 0.25, 3.00, 3.23, 3.45)
        for i, (k, v) in enumerate(bullets):
            add_kv_para(tf_b, k, v, size=8.9, space_after=6, line_spacing=1.12, first=(i == 0))

    # ==========================================================================
    # SLIDE 06: DỮ LIỆU DEMO & LỘ TRÌNH DEMO TRỰC TIẾP (4 NHÓM NGƯỜI DÙNG)
    # ==========================================================================
    s6 = prs.slides.add_slide(blank_layout)
    add_base_chrome(
        s6, 6, "CHUYỂN SANG DEMO TRỰC TIẾP", C_PEACH,
        "Dữ liệu chuẩn bị & Kịch bản Demo 4 nhóm người dùng",
        "Dữ liệu sạch từ data.sql sẵn sàng để trình diễn toàn bộ luồng nghiệp vụ từ ngoài vào trong"
    )

    # Thanh tóm tắt data.sql gọn gàng (thay thế slide ERD)
    add_shadow_card(s6, 0.80, 2.02, 11.73, 0.50, C_SAGE, line_pt=1.6, radius=0.18, offset=0.05)
    _, tf_ds = add_textbox(s6, 0.95, 2.05, 11.43, 0.44, MSO_ANCHOR.MIDDLE)
    add_kv_para(
        tf_ds,
        "Dữ liệu khởi tạo (data.sql - 166 lệnh sạch): ",
        "5 Tài khoản phân quyền  •  10 Bàn ăn (T01-VIP02)  •  22 Món Bếp Việt  •  25 Đơn đặt bàn (4 tháng, 5 trạng thái)  •  100 Chi tiết món.",
        size=9.2, key_color=C_INK, val_color=C_INK, space_after=0, line_spacing=1.0, first=True
    )

    demo_steps = [
        ("01 // KHÔNG ĐĂNG NHẬP", C_SAGE, "Trải nghiệm Khách vãng lai (Trịnh Thế Mạnh)",
         "• Trang chủ, tìm kiếm & lọc 22 món ăn; tra cứu sơ đồ 10 bàn trống.\n• Quét QR tại bàn (/table/T01) gọi món trực tiếp & dùng Trợ lý AI Gemini phối vị mâm cơm theo ngân sách."),
        ("02 // KHÁCH MUA HÀNG", C_LAVENDER, "Thành viên đặt bàn, VNPAY & Hóa đơn (Nguyễn Hoàng Sang)",
         "• Đăng nhập JWT (khachhang / 123456) hoặc Google OAuth2; đặt bàn trước (khóa chống trùng) & thanh toán VNPAY.\n• Kiểm tra Email xác nhận qua Gmail SMTP, xem lịch sử đơn hàng & tải Hóa đơn PDF (OpenPDF)."),
        ("03 // NHÂN VIÊN BÁN HÀNG", C_ROSE, "Điều phối Bếp KDS & Phục vụ bàn (Đinh Phúc Thịnh)",
         "• Đăng nhập ROLE_STAFF (staff01): Tiếp nhận đơn trên Bếp KDS, chuyển trạng thái Nấu -> Lên món.\n• Check-in khách nhận bàn, xác nhận thanh toán tiền mặt và giải phóng bàn trống tự động."),
        ("04 // QUẢN LÝ HỆ THỐNG", C_PEACH, "Quản trị Thực đơn, QR & Thống kê (Cả nhóm phối hợp)",
         "• Đăng nhập ROLE_ADMIN (admin): Thêm/sửa món ăn & upload ảnh Cloudinary; tạo bàn mới, sinh & tải QR (ZXing).\n• Quản trị tài khoản người dùng & xem biểu đồ doanh thu 4 tháng tổng hợp từ 25 đơn chuẩn.")
    ]
    for idx, (step_lbl, col_c, step_title, step_body) in enumerate(demo_steps):
        ty = 2.68 + idx * 1.04
        add_shadow_card(s6, 0.80, ty, 11.73, 0.94, C_WHITE, radius=0.04)
        add_pill(s6, 1.00, ty + 0.21, 2.35, 0.52, step_lbl, col_c, font_size=9.3, bold=True, radius=0.20)
        _, tf_d = add_textbox(s6, 3.55, ty + 0.06, 8.78, 0.82)
        add_para(tf_d, step_title, size=10.2, bold=True, color=C_INK, space_after=2, first=True)
        for ln in step_body.split("\n"):
            add_para(tf_d, ln, size=8.7, bold=False, color=C_MUTED, space_after=1, line_spacing=1.08)

    # ==========================================================================
    # SLIDE 07: CẢM ƠN & HỎI ĐÁP (WINDOW MOCKUP)
    # ==========================================================================
    s7 = prs.slides.add_slide(blank_layout)
    add_base_chrome(s7, 7)
    add_window_mockup(s7, 1.55, 1.05, 10.23, 5.20, "Demo sản phẩm & Vấn đáp // Nhóm SmartOrder", bar_color=C_SAGE)

    _, tf7 = add_textbox(s7, 1.95, 1.85, 9.43, 2.40)
    add_para(tf7, "CẢM ƠN THẦY ĐÃ LẮNG NGHE!", size=27.0, bold=True, color=C_INK, align=PP_ALIGN.CENTER, space_after=10, first=True)
    add_para(tf7, "Bắt Đầu Phần Demo Sản Phẩm & Vấn Đáp Mã Nguồn (Q & A)", size=14.0, bold=True, color=C_MUTED, align=PP_ALIGN.CENTER, space_after=10)
    add_para(tf7, "Nhóm SmartOrder (Đinh Phúc Thịnh • Trịnh Thế Mạnh • Nguyễn Hoàng Sang)\nsẵn sàng chạy demo trực tiếp trên hệ thống và mở code Spring Boot 3 trả lời câu hỏi.", size=11.0, bold=False, color=C_MUTED, align=PP_ALIGN.CENTER, space_after=0)

    add_pill(s7, 1.95, 4.70, 2.15, 0.45, "Spring Boot 3.4", C_ROSE, font_size=10.0)
    add_pill(s7, 4.35, 4.70, 2.15, 0.45, "React 19 + TS", C_SAGE, font_size=10.0)
    add_pill(s7, 6.75, 4.70, 2.15, 0.45, "data.sql Sẵn sàng", C_PEACH, font_size=10.0)
    add_pill(s7, 9.15, 4.70, 2.15, 0.45, "33.3% / Thành viên", C_LAVENDER, font_size=10.0)

    prs.save(output_path)
    print(f"Da tao thanh cong file PowerPoint: {output_path} ({os.path.getsize(output_path):,} bytes)")


if __name__ == '__main__':
    build_slides()
