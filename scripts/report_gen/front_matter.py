import copy
import docx
from docx.shared import Inches, Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from report_gen.styles import (
    FONT_NAME, COLOR_BLACK, add_heading_1, add_heading_2,
    add_body_p, add_table_data
)

def setup_cover_and_front_matter(doc, template_path=r'd:\SwitftRide\Bao_cao_SwiftRide.docx'):
    # =========================================================================
    # SECTION 0: TRANG BÌA CHÍNH DUY NHẤT (CÓ KHUNG VIỀN ĐÔI & LOGO SGU)
    # =========================================================================
    s0 = doc.sections[0]
    s0.left_margin = Cm(3.0)
    s0.right_margin = Cm(2.0)
    s0.top_margin = Cm(2.0)
    s0.bottom_margin = Cm(2.0)
    s0.page_width = Cm(21.0)
    s0.page_height = Cm(29.7)

    # Sao chép khung viền đôi chuẩn SGU từ template
    try:
        orig = docx.Document(template_path)
        s0_orig = orig.sections[0]
        pgBorders = s0_orig._sectPr.find(qn('w:pgBorders'))
        if pgBorders is not None:
            s0._sectPr.append(copy.deepcopy(pgBorders))
    except Exception as e:
        print(f"Warning: Could not copy pgBorders: {e}")

    # Tiêu đề trường
    p1 = doc.add_paragraph()
    p1.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p1.paragraph_format.space_before = Pt(4)
    p1.paragraph_format.space_after = Pt(2)
    p1.paragraph_format.line_spacing = 1.15
    r1 = p1.add_run("ỦY BAN NHÂN DÂN THÀNH PHỐ HỒ CHÍ MINH")
    r1.font.name = FONT_NAME
    r1.font.size = Pt(13)
    r1.bold = True
    r1.font.color.rgb = COLOR_BLACK

    p2 = doc.add_paragraph()
    p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p2.paragraph_format.space_before = Pt(2)
    p2.paragraph_format.space_after = Pt(2)
    p2.paragraph_format.line_spacing = 1.15
    r2 = p2.add_run("TRƯỜNG ĐẠI HỌC SÀI GÒN")
    r2.font.name = FONT_NAME
    r2.font.size = Pt(14)
    r2.bold = True
    r2.font.color.rgb = COLOR_BLACK

    p3 = doc.add_paragraph()
    p3.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p3.paragraph_format.space_before = Pt(2)
    p3.paragraph_format.space_after = Pt(14)
    p3.paragraph_format.line_spacing = 1.15
    r3 = p3.add_run("KHOA CÔNG NGHỆ THÔNG TIN")
    r3.font.name = FONT_NAME
    r3.font.size = Pt(14)
    r3.bold = True
    r3.font.color.rgb = COLOR_BLACK

    # Logo Trường Đại học Sài Gòn
    p_logo = doc.add_paragraph()
    p_logo.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_logo.paragraph_format.space_before = Pt(6)
    p_logo.paragraph_format.space_after = Pt(16)
    r_logo = p_logo.add_run()
    r_logo.add_picture("docs/report_assets/sgu_logo.png", width=Inches(1.4))

    # Tên loại báo cáo
    p_type = doc.add_paragraph()
    p_type.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_type.paragraph_format.space_before = Pt(4)
    p_type.paragraph_format.space_after = Pt(2)
    r_type = p_type.add_run("BÁO CÁO ĐỒ ÁN HỌC PHẦN")
    r_type.font.name = FONT_NAME
    r_type.font.size = Pt(15)
    r_type.bold = True
    r_type.font.color.rgb = COLOR_BLACK

    p_course = doc.add_paragraph()
    p_course.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_course.paragraph_format.space_before = Pt(2)
    p_course.paragraph_format.space_after = Pt(14)
    r_course = p_course.add_run("CHUYÊN ĐỀ J2EE")
    r_course.font.name = FONT_NAME
    r_course.font.size = Pt(17)
    r_course.bold = True
    r_course.font.color.rgb = COLOR_BLACK

    p_topic = doc.add_paragraph()
    p_topic.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_topic.paragraph_format.space_before = Pt(4)
    p_topic.paragraph_format.space_after = Pt(4)
    p_topic.paragraph_format.line_spacing = 1.25
    r_topic_pre = p_topic.add_run("ĐỀ TÀI:\n")
    r_topic_pre.font.name = FONT_NAME
    r_topic_pre.font.size = Pt(13)
    r_topic_pre.bold = True
    r_topic_pre.font.color.rgb = COLOR_BLACK

    r_topic_name = p_topic.add_run("XÂY DỰNG HỆ THỐNG QUẢN LÝ ĐẶT BÀN VÀ GỌI MÓN TRỰC TUYẾN\nNHÀ HÀNG ẨM THỰC BẾP VIỆT (SMARTORDER)")
    r_topic_name.font.name = FONT_NAME
    r_topic_name.font.size = Pt(14)
    r_topic_name.bold = True
    r_topic_name.font.color.rgb = COLOR_BLACK

    # Thông tin giảng viên và sinh viên thực hiện
    p_info = doc.add_paragraph()
    p_info.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p_info.paragraph_format.left_indent = Cm(3.2)
    p_info.paragraph_format.space_before = Pt(18)
    p_info.paragraph_format.space_after = Pt(20)
    p_info.paragraph_format.line_spacing = 1.25

    r_info = p_info.add_run(
        "Giảng viên hướng dẫn:\tThầy Nguyễn Thanh Phước\n"
        "Sinh viên thực hiện:\n"
        "\t1. Đinh Phúc Thịnh\t\tMSSV: 3122560072 (Nhóm trưởng)\n"
        "\t2. Trịnh Thế Mạnh\t\tMSSV: 3123410211\n"
        "\t3. Nguyễn Hoàng Sang\t\tMSSV: 3122410356\n"
    )
    r_info.font.name = FONT_NAME
    r_info.font.size = Pt(12.5)
    r_info.font.color.rgb = COLOR_BLACK

    # Địa điểm và năm
    p_foot = doc.add_paragraph()
    p_foot.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_foot.paragraph_format.space_before = Pt(12)
    p_foot.paragraph_format.space_after = Pt(0)
    r_foot = p_foot.add_run("TP. HỒ CHÍ MINH, THÁNG 12 NĂM 2026")
    r_foot.font.name = FONT_NAME
    r_foot.font.size = Pt(12)
    r_foot.bold = True
    r_foot.font.color.rgb = COLOR_BLACK

    # =========================================================================
    # SECTION 1: FRONT MATTER (TRANG 2 BẮT ĐẦU NGAY VỚI LỜI CAM ĐOAN)
    # Tuyệt đối KHÔNG có khung viền (loại bỏ pgBorders kế thừa từ Section 0)
    # =========================================================================
    s1 = doc.add_section()
    s1.left_margin = Cm(3.0)
    s1.right_margin = Cm(2.0)
    s1.top_margin = Cm(2.0)
    s1.bottom_margin = Cm(2.0)
    s1.page_width = Cm(21.0)
    s1.page_height = Cm(29.7)
    s1.footer.is_linked_to_previous = False

    # Xóa bỏ hoàn toàn khung viền ở Section 1
    pgBorders_s1 = s1._sectPr.find(qn('w:pgBorders'))
    if pgBorders_s1 is not None:
        s1._sectPr.remove(pgBorders_s1)

    # Đánh số trang kiểu La Mã nhỏ (i, ii, iii...)
    pgNumType1 = OxmlElement('w:pgNumType')
    pgNumType1.set(qn('w:fmt'), 'lowerRoman')
    pgNumType1.set(qn('w:start'), '1')
    s1._sectPr.append(pgNumType1)

    f1 = s1.footer.paragraphs[0]
    f1.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rf1 = f1.add_run()
    rf1.font.name = FONT_NAME
    rf1.font.size = Pt(11)
    rf1.font.color.rgb = COLOR_BLACK
    fld1 = parse_xml(r'<w:fldSimple %s w:instr="PAGE"/>' % nsdecls('w'))
    rf1._r.append(fld1)

    # 1. LỜI CAM ĐOAN (TRANG THỨ 2 CỦA BÁO CÁO)
    p_lc_title = doc.add_paragraph()
    p_lc_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_lc_title.paragraph_format.space_before = Pt(16)
    p_lc_title.paragraph_format.space_after = Pt(14)
    r_lct = p_lc_title.add_run("LỜI CAM ĐOAN")
    r_lct.font.name = FONT_NAME
    r_lct.font.size = Pt(16)
    r_lct.bold = True
    r_lct.font.color.rgb = COLOR_BLACK

    add_body_p(doc, "Nhóm sinh viên chúng em xin cam đoan đề tài đồ án học phần Chuyên Đề J2EE với tên gọi \"Xây dựng Hệ thống Quản lý Đặt bàn và Gọi món Trực tuyến - Nhà hàng Ẩm thực Bếp Việt (SmartOrder)\" là công trình nghiên cứu và phát triển phần mềm độc lập, nghiêm túc của các thành viên trong nhóm dưới sự định hướng, hướng dẫn tận tình của Thầy Nguyễn Thanh Phước.")
    add_body_p(doc, "Toàn bộ các mô hình kiến trúc phân tán Microservices, sơ đồ cơ sở dữ liệu quan hệ, mã nguồn tầng Backend Spring Boot 3.4, giao diện tầng Frontend React 19 / TypeScript, các module tích hợp dịch vụ thanh toán trực tuyến VNPAY, gửi email tự động qua Gmail SMTP, sinh mã QR động với ZXing và Trợ lý AI Gemini tư vấn thực đơn đều do nhóm trực tiếp tìm hiểu, thiết kế và hiện thực thực tế.")
    add_body_p(doc, "Tất cả các tài liệu tham khảo, các công cụ, framework và thư viện mã nguồn mở được sử dụng trong suốt quá trình triển khai dự án đều có xuất xứ rõ ràng, trích dẫn hợp lệ theo đúng quy chuẩn học thuật của Trường Đại học Sài Gòn. Nhóm xin hoàn toàn chịu trách nhiệm trước Hội đồng chấm đồ án và Khoa Công nghệ Thông tin nếu xảy ra bất kỳ sự sao chép, vi phạm liêm chính học thuật nào.")

    p_sig = doc.add_paragraph()
    p_sig.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    p_sig.paragraph_format.space_before = Pt(16)
    p_sig.paragraph_format.space_after = Pt(0)
    p_sig.paragraph_format.line_spacing = 1.2
    r_sig = p_sig.add_run(
        "TP. Hồ Chí Minh, ngày 08 tháng 12 năm 2026\n"
        "Nhóm sinh viên thực hiện\n\n\n\n\n"
        "Đinh Phúc Thịnh\n"
        "Trịnh Thế Mạnh\n"
        "Nguyễn Hoàng Sang"
    )
    r_sig.font.name = FONT_NAME
    r_sig.font.size = Pt(12.5)
    r_sig.font.color.rgb = COLOR_BLACK

    # 2. LỜI CẢM ƠN (TRANG THỨ 3 CỦA BÁO CÁO)
    doc.add_page_break()
    p_lco_title = doc.add_paragraph()
    p_lco_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_lco_title.paragraph_format.space_before = Pt(16)
    p_lco_title.paragraph_format.space_after = Pt(14)
    r_lcot = p_lco_title.add_run("LỜI CẢM ƠN")
    r_lcot.font.name = FONT_NAME
    r_lcot.font.size = Pt(16)
    r_lcot.bold = True
    r_lcot.font.color.rgb = COLOR_BLACK

    add_body_p(doc, "Lời đầu tiên, nhóm sinh viên chúng em xin bày tỏ lòng biết ơn sâu sắc và chân thành nhất đến Thầy Nguyễn Thanh Phước, giảng viên trực tiếp giảng dạy và phụ trách hướng dẫn học phần Chuyên Đề J2EE tại Trường Đại học Sài Gòn. Trong suốt học kỳ qua, Thầy đã truyền đạt cho chúng em những nền tảng kiến thức vô cùng quý báu về kiến trúc phát triển ứng dụng doanh nghiệp hiện đại với nền tảng Java/Spring, phương pháp thiết kế phần mềm theo mô hình dịch vụ phân tán, cũng như luôn tạo điều kiện, tận tình định hướng và góp ý để nhóm hoàn thiện đồ án này.")
    add_body_p(doc, "Nhóm cũng xin chân thành cảm ơn quý Thầy Cô trong Khoa Công nghệ Thông tin - Trường Đại học Sài Gòn đã luôn tâm huyết giảng dạy, trang bị cho chúng em nền tảng kiến thức vững chắc về lập trình nâng cao, cơ sở dữ liệu và công nghệ phần mềm trong suốt những năm tháng học tập tại trường.")
    add_body_p(doc, "Dù các thành viên trong nhóm đã nỗ lực hết mình với tinh thần học hỏi cao nhất để xây dựng hệ thống hoàn chỉnh từ thiết kế kiến trúc, hiện thực tính năng đến kiểm thử thực tế, song do giới hạn về mặt thời gian và kinh nghiệm thực tiễn, đề tài khó tránh khỏi những điểm còn có thể tối ưu hơn nữa. Nhóm rất mong sẽ nhận được những ý kiến đánh giá, nhận xét quý báu từ Thầy để hệ thống ngày càng hoàn thiện và có thể ứng dụng rộng rãi vào thực tế cuộc sống.")

    # 3. MỤC LỤC
    doc.add_page_break()
    p_toc_title = doc.add_paragraph()
    p_toc_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_toc_title.paragraph_format.space_before = Pt(16)
    p_toc_title.paragraph_format.space_after = Pt(14)
    r_toct = p_toc_title.add_run("MỤC LỤC")
    r_toct.font.name = FONT_NAME
    r_toct.font.size = Pt(16)
    r_toct.bold = True
    r_toct.font.color.rgb = COLOR_BLACK

    p_toc = doc.add_paragraph()
    p_toc.paragraph_format.space_before = Pt(4)
    p_toc.paragraph_format.space_after = Pt(4)
    r_toc_begin = p_toc.add_run()
    fld_toc = parse_xml(
        f'<w:fldSimple {nsdecls("w")} w:instr="TOC \\o &quot;1-3&quot; \\h \\z \\u">'
        f'<w:r><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="24"/></w:rPr><w:t>Đang cập nhật mục lục...</w:t></w:r>'
        f'</w:fldSimple>'
    )
    r_toc_begin._r.append(fld_toc)

    # 4. DANH MỤC THUẬT NGỮ VÀ TỪ VIẾT TẮT
    doc.add_page_break()
    p_abbr_title = doc.add_paragraph()
    p_abbr_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_abbr_title.paragraph_format.space_before = Pt(16)
    p_abbr_title.paragraph_format.space_after = Pt(14)
    r_abtrt = p_abbr_title.add_run("DANH MỤC THUẬT NGỮ VÀ TỪ VIẾT TẮT")
    r_abtrt.font.name = FONT_NAME
    r_abtrt.font.size = Pt(16)
    r_abtrt.bold = True
    r_abtrt.font.color.rgb = COLOR_BLACK

    abbr_headers = ["Ký hiệu viết tắt", "Thuật ngữ tiếng Anh đầy đủ", "Ý nghĩa / Định nghĩa trong hệ thống"]
    abbr_data = [
        ["AMQP", "Advanced Message Queuing Protocol", "Giao thức hàng đợi thông điệp bất đồng bộ kết nối Microservices với RabbitMQ"],
        ["API", "Application Programming Interface", "Giao diện lập trình ứng dụng giao tiếp giữa Client và Server"],
        ["API Gateway", "Application Programming Interface Gateway", "Cổng truy cập hợp nhất định tuyến động lb://, xác thực biên, giới hạn tần suất và quản lý CORS (Spring Cloud Gateway)"],
        ["BCrypt", "Blowfish-based Cryptographic Hash", "Thuật toán băm mật khẩu một chiều có muối (Salted Hash) an toàn"],
        ["CDN", "Content Delivery Network", "Mạng phân phối nội dung tĩnh đám mây (Cloudinary) lưu trữ ảnh món ăn"],
        ["Circuit Breaker", "Resilience4j Circuit Breaker", "Cơ chế ngắt mạch chịu lỗi tự động khi dịch vụ đích gián đoạn hoặc quá tải"],
        ["CORS", "Cross-Origin Resource Sharing", "Cơ chế kiểm soát truy cập tài nguyên giữa các nguồn khác nhau"],
        ["CRUD", "Create, Read, Update, Delete", "Các thao tác cơ bản trên dữ liệu (Thêm, Đọc, Sửa, Xóa)"],
        ["CSDL", "Cơ sở dữ liệu (Database)", "Hệ thống lưu trữ và quản trị dữ liệu có cấu trúc"],
        ["DTO", "Data Transfer Object", "Đối tượng truyền tải dữ liệu giữa các tầng kiến trúc và qua mạng"],
        ["ERD", "Entity Relationship Diagram", "Sơ đồ mô hình hóa quan hệ giữa các thực thể cơ sở dữ liệu"],
        ["HMAC", "Hash-based Message Authentication Code", "Mã xác thực thông điệp dựa trên hàm băm mật mã (SHA-512 với VNPay)"],
        ["IPN", "Instant Payment Notification", "Cơ chế thông báo kết quả thanh toán tức thời giữa server với server"],
        ["J2EE", "Java 2 Platform, Enterprise Edition", "Nền tảng tiêu chuẩn công nghệ Java dành cho ứng dụng doanh nghiệp"],
        ["JPA", "Jakarta Persistence API", "Đặc tả kỹ thuật quản lý dữ liệu đối tượng quan hệ (ORM) trong Java"],
        ["JWT", "JSON Web Token", "Chuẩn mã hóa thông tin xác thực người dùng không trạng thái (Stateless)"],
        ["KDS", "Kitchen Display System", "Hệ thống màn hình hiển thị và điều phối đơn món dành riêng cho bộ phận Bếp"],
        ["OAuth2", "Open Authorization 2.0", "Giao thức ủy quyền mở cho phép đăng nhập nhanh qua Google Identity"],
        ["ORM", "Object-Relational Mapping", "Kỹ thuật ánh xạ giữa đối tượng hướng đối tượng và bảng quan hệ CSDL"],
        ["QR Code", "Quick Response Code", "Mã vạch phản hồi nhanh dạng ma trận điểm hai chiều"],
        ["RBAC", "Role-Based Access Control", "Mô hình kiểm soát truy cập và phân quyền người dùng dựa trên vai trò"],
        ["REST", "Representational State Transfer", "Kiến trúc thiết kế dịch vụ web truyền dữ liệu định dạng JSON"],
        ["Service Discovery", "Netflix Eureka Service Registry", "Trung tâm đăng ký và khám phá vị trí động các instance microservice (:8761)"],
        ["SMTP", "Simple Mail Transfer Protocol", "Giao thức truyền tải thư điện tử đơn giản (Gmail SMTP)"],
        ["SPA", "Single Page Application", "Ứng dụng web trang đơn tải nhanh và chuyển trang mượt mà (React 19)"],
        ["SSL / TLS", "Secure Sockets Layer / Transport Layer Security", "Giao thức bảo mật mã hóa đường truyền mạng"],
        ["STOMP", "Simple Text Oriented Messaging Protocol", "Giao thức nhắn tin nhẹ chạy trên nền WebSocket dùng đồng bộ Bếp KDS và Sơ đồ bàn thời gian thực"],
        ["TTL", "Time To Live", "Thời gian tồn tại của dữ liệu lưu đệm trong Redis Cache trước khi tự động hết hạn"],
        ["WebSocket", "WebSocket Protocol", "Giao thức kết nối hai chiều thời gian thực giữa trình duyệt và máy chủ (/api/v1/realtime)"]
    ]
    add_table_data(doc, abbr_headers, abbr_data, [Cm(3.2), Cm(5.8), Cm(7.0)])

    # 5. DANH MỤC BẢNG BIỂU
    doc.add_page_break()
    p_lot_title = doc.add_paragraph()
    p_lot_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_lot_title.paragraph_format.space_before = Pt(16)
    p_lot_title.paragraph_format.space_after = Pt(14)
    r_lott = p_lot_title.add_run("DANH MỤC BẢNG BIỂU")
    r_lott.font.name = FONT_NAME
    r_lott.font.size = Pt(16)
    r_lott.bold = True
    r_lott.font.color.rgb = COLOR_BLACK

    p_lot = doc.add_paragraph()
    p_lot.paragraph_format.space_before = Pt(4)
    p_lot.paragraph_format.space_after = Pt(4)
    r_lot_begin = p_lot.add_run()
    fld_lot = parse_xml(
        f'<w:fldSimple {nsdecls("w")} w:instr="TOC \\h \\z \\c &quot;Bảng&quot;">'
        f'<w:r><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="24"/></w:rPr><w:t>Đang cập nhật danh mục bảng biểu...</w:t></w:r>'
        f'</w:fldSimple>'
    )
    r_lot_begin._r.append(fld_lot)

    # 6. DANH MỤC HÌNH VẼ, ĐỒ THỊ
    doc.add_page_break()
    p_lof_title = doc.add_paragraph()
    p_lof_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_lof_title.paragraph_format.space_before = Pt(16)
    p_lof_title.paragraph_format.space_after = Pt(14)
    r_loft = p_lof_title.add_run("DANH MỤC CÁC HÌNH VẼ, ĐỒ THỊ")
    r_loft.font.name = FONT_NAME
    r_loft.font.size = Pt(16)
    r_loft.bold = True
    r_loft.font.color.rgb = COLOR_BLACK

    p_lof = doc.add_paragraph()
    p_lof.paragraph_format.space_before = Pt(4)
    p_lof.paragraph_format.space_after = Pt(4)
    r_lof_begin = p_lof.add_run()
    fld_lof = parse_xml(
        f'<w:fldSimple {nsdecls("w")} w:instr="TOC \\h \\z \\c &quot;Hình&quot;">'
        f'<w:r><w:rPr><w:rFonts w:ascii="{FONT_NAME}" w:hAnsi="{FONT_NAME}"/><w:sz w:val="24"/></w:rPr><w:t>Đang cập nhật danh mục hình vẽ...</w:t></w:r>'
        f'</w:fldSimple>'
    )
    r_lof_begin._r.append(fld_lof)

    # =========================================================================
    # SECTION 2: MAIN BODY (BẮT ĐẦU CHƯƠNG 1 TỪ TRANG 1 SỐ Ả RẬP)
    # Tuyệt đối KHÔNG có khung viền (loại bỏ pgBorders)
    # =========================================================================
    s2 = doc.add_section()
    s2.left_margin = Cm(3.0)
    s2.right_margin = Cm(2.0)
    s2.top_margin = Cm(2.0)
    s2.bottom_margin = Cm(2.0)
    s2.page_width = Cm(21.0)
    s2.page_height = Cm(29.7)
    s2.footer.is_linked_to_previous = False

    # Xóa bỏ hoàn toàn khung viền ở Section 2
    pgBorders_s2 = s2._sectPr.find(qn('w:pgBorders'))
    if pgBorders_s2 is not None:
        s2._sectPr.remove(pgBorders_s2)

    pgNumType2 = OxmlElement('w:pgNumType')
    pgNumType2.set(qn('w:fmt'), 'decimal')
    pgNumType2.set(qn('w:start'), '1')
    s2._sectPr.append(pgNumType2)

    f2 = s2.footer.paragraphs[0]
    f2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rf2 = f2.add_run()
    rf2.font.name = FONT_NAME
    rf2.font.size = Pt(11)
    rf2.font.color.rgb = COLOR_BLACK
    fld2 = parse_xml(r'<w:fldSimple %s w:instr="PAGE"/>' % nsdecls('w'))
    rf2._r.append(fld2)

    return s2
