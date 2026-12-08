import os
import matplotlib.pyplot as plt
import matplotlib.patches as patches
from PIL import Image, ImageDraw, ImageFont

def generate_erd_diagram(output_path="docs/report_assets/diagrams/erd_diagram.png"):
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    fig, ax = plt.subplots(figsize=(15, 11.5), dpi=300)
    ax.set_facecolor('#FAFAFA')
    fig.patch.set_facecolor('#FAFAFA')
    ax.axis('off')

    # Define entities matching 100% Data Dictionary Tables 2.1 - 2.5
    entities = {
        'USERS': {
            'x': 0.4, 'y': 6.8, 'w': 4.0, 'h': 3.8,
            'title': 'USERS (auth-user-service)',
            'fields': [
                ('PK', 'id', 'BIGINT'),
                ('UK', 'username', 'VARCHAR(60)'),
                (' ', 'password', 'VARCHAR(255)'),
                ('UK', 'email', 'VARCHAR(120)'),
                (' ', 'full_name', 'VARCHAR(120)'),
                (' ', 'phone', 'VARCHAR(20)'),
                (' ', 'role', 'VARCHAR(20)'),
                (' ', 'auth_provider', 'VARCHAR(20)'),
                (' ', 'avatar_url', 'VARCHAR(255)'),
                (' ', 'active', 'BOOLEAN'),
                (' ', 'created_at', 'TIMESTAMP')
            ]
        },
        'DINING_TABLES': {
            'x': 5.3, 'y': 7.5, 'w': 4.1, 'h': 3.1,
            'title': 'DINING_TABLES (catalog-table-service)',
            'fields': [
                ('PK', 'id', 'BIGINT'),
                ('UK', 'table_number', 'VARCHAR(30)'),
                (' ', 'capacity', 'INT'),
                (' ', 'area', 'VARCHAR(50)'),
                (' ', 'status', 'VARCHAR(20)'),
                (' ', 'qr_code_url', 'VARCHAR(255)'),
                (' ', 'active', 'BOOLEAN'),
                (' ', 'created_at', 'TIMESTAMP')
            ]
        },
        'MENU_ITEMS': {
            'x': 10.3, 'y': 7.5, 'w': 4.1, 'h': 3.1,
            'title': 'MENU_ITEMS (catalog-table-service)',
            'fields': [
                ('PK', 'id', 'BIGINT'),
                (' ', 'name', 'VARCHAR(120)'),
                (' ', 'price', 'DECIMAL(12,2)'),
                (' ', 'description', 'TEXT'),
                (' ', 'category', 'VARCHAR(50)'),
                (' ', 'image_url', 'VARCHAR(255)'),
                (' ', 'status', 'VARCHAR(20)'),
                (' ', 'created_at', 'TIMESTAMP')
            ]
        },
        'RESERVATION_ORDERS': {
            'x': 2.3, 'y': 0.6, 'w': 4.8, 'h': 5.2,
            'title': 'RESERVATION_ORDERS (booking-order-service)',
            'fields': [
                ('PK', 'id', 'BIGINT'),
                ('UK', 'order_code', 'VARCHAR(50)'),
                ('FK', 'user_id', 'BIGINT (ref USERS)'),
                ('FK', 'table_id', 'BIGINT (ref TABLES)'),
                (' ', 'table_number', 'VARCHAR(30)'),
                (' ', 'reservation_time', 'TIMESTAMP'),
                (' ', 'party_size', 'INT'),
                (' ', 'total_amount', 'DECIMAL(12,2)'),
                (' ', 'status', 'VARCHAR(20)'),
                (' ', 'payment_status', 'VARCHAR(20)'),
                (' ', 'payment_method', 'VARCHAR(20)'),
                (' ', 'vnpay_txn_ref', 'VARCHAR(50)'),
                (' ', 'contact_name', 'VARCHAR(120)'),
                (' ', 'contact_phone', 'VARCHAR(20)'),
                (' ', 'contact_email', 'VARCHAR(120)'),
                (' ', 'note', 'VARCHAR(255)'),
                (' ', 'created_at', 'TIMESTAMP')
            ]
        },
        'ORDER_ITEMS': {
            'x': 9.4, 'y': 2.0, 'w': 4.6, 'h': 3.2,
            'title': 'ORDER_ITEMS (booking-order-service)',
            'fields': [
                ('PK', 'id', 'BIGINT'),
                ('FK', 'order_id', 'BIGINT (ref ORDERS)'),
                ('FK', 'menu_item_id', 'BIGINT (ref MENU)'),
                (' ', 'menu_item_name', 'VARCHAR(120)'),
                (' ', 'unit_price', 'DECIMAL(12,2)'),
                (' ', 'quantity', 'INT'),
                (' ', 'subtotal', 'DECIMAL(12,2)'),
                (' ', 'note', 'VARCHAR(255)')
            ]
        }
    }

    # Draw entity boxes
    for name, ent in entities.items():
        x, y, w, h = ent['x'], ent['y'], ent['w'], ent['h']
        rect = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.08,rounding_size=0.15",
                                      edgecolor="#1E3A8A", facecolor="#FFFFFF", linewidth=1.5, zorder=2)
        ax.add_patch(rect)
        header_h = 0.52
        header_rect = patches.FancyBboxPatch((x, y + h - header_h), w, header_h,
                                             boxstyle="round,pad=0.08,rounding_size=0.15",
                                             edgecolor="#1E3A8A", facecolor="#1E3A8A", linewidth=1.5, zorder=3)
        ax.add_patch(header_rect)
        ax.text(x + w/2, y + h - header_h/2, ent['title'], color="white", fontsize=8.5,
                fontweight='bold', ha='center', va='center', zorder=4)

        cur_y = y + h - header_h - 0.25
        step_y = (h - header_h - 0.3) / len(ent['fields'])
        for key_type, f_name, f_type in ent['fields']:
            k_color = '#B91C1C' if key_type in ['PK', 'UK'] else ('#1D4ED8' if key_type == 'FK' else '#4B5563')
            ax.text(x + 0.15, cur_y, key_type, color=k_color, fontsize=7.5, fontweight='bold', va='center', zorder=4)
            ax.text(x + 0.65, cur_y, f_name, color="#111827", fontsize=7.5,
                    fontweight='bold' if key_type != ' ' else 'normal', va='center', zorder=4)
            ax.text(x + w - 0.15, cur_y, f_type, color="#4B5563", fontsize=7, ha='right', va='center', zorder=4)
            cur_y -= step_y

    # Draw Relationships (arrows/lines)
    # 1. USERS -> RESERVATION_ORDERS
    ax.annotate("", xy=(3.6, 5.88), xytext=(2.4, 6.72),
                arrowprops=dict(arrowstyle="->,head_width=0.3,head_length=0.4", color="#1E3A8A", lw=1.8, ls="--"))
    ax.text(2.1, 6.25, "1 : N (user_id)", fontsize=8, color="#1E3A8A", fontweight='bold',
            bbox=dict(boxstyle="square,pad=0.2", fc="#EFF6FF", ec="none"))

    # 2. DINING_TABLES -> RESERVATION_ORDERS
    ax.annotate("", xy=(5.6, 5.88), xytext=(7.2, 7.42),
                arrowprops=dict(arrowstyle="->,head_width=0.3,head_length=0.4", color="#1E3A8A", lw=1.8, ls="--"))
    ax.text(6.3, 6.55, "1 : N (table_id)", fontsize=8, color="#1E3A8A", fontweight='bold',
            bbox=dict(boxstyle="square,pad=0.2", fc="#EFF6FF", ec="none"))

    # 3. RESERVATION_ORDERS -> ORDER_ITEMS
    ax.annotate("", xy=(9.32, 3.5), xytext=(7.18, 3.5),
                arrowprops=dict(arrowstyle="->,head_width=0.3,head_length=0.4", color="#B91C1C", lw=2.0))
    ax.text(7.55, 3.75, "1 : N (Cascade)", fontsize=8, color="#B91C1C", fontweight='bold',
            bbox=dict(boxstyle="square,pad=0.2", fc="#FEF2F2", ec="none"))

    # 4. MENU_ITEMS -> ORDER_ITEMS
    ax.annotate("", xy=(11.7, 5.28), xytext=(12.3, 7.42),
                arrowprops=dict(arrowstyle="->,head_width=0.3,head_length=0.4", color="#047857", lw=1.8, ls="--"))
    ax.text(11.3, 6.3, "1 : N (menu_item_id)", fontsize=8, color="#047857", fontweight='bold',
            bbox=dict(boxstyle="square,pad=0.2", fc="#ECFDF5", ec="none"))

    ax.set_xlim(0, 14.8)
    ax.set_ylim(0.3, 11.0)
    plt.tight_layout()
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    plt.close()
    print(f"Generated ERD Diagram: {output_path}")

def generate_architecture_diagram(output_path="docs/report_assets/diagrams/microservices_architecture.png"):
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    fig, ax = plt.subplots(figsize=(14, 9), dpi=300)
    ax.set_facecolor('#F8FAFC')
    fig.patch.set_facecolor('#F8FAFC')
    ax.axis('off')

    # 1. CLIENT LAYER
    rect_client = patches.FancyBboxPatch((0.6, 6.8), 12.8, 1.8, boxstyle="round,pad=0.1,rounding_size=0.15",
                                         edgecolor="#0284C7", facecolor="#E0F2FE", linewidth=1.5)
    ax.add_patch(rect_client)
    ax.text(1.0, 8.2, "CLIENT LAYER (React 19 + TypeScript + Vite + Tailwind CSS)", fontsize=10, fontweight='bold', color="#0369A1")

    clients = [
        ("Khách Hàng (Customer Web)", "Trang chủ, Menu, Sơ đồ bàn,\nĐặt bàn, Giỏ hàng, VNPAY", 1.0),
        ("Khách Tại Bàn (QR Code)", "Quét QR gọi món tại bàn,\nXem menu thời gian thực", 4.2),
        ("Nhân Viên Bếp (Kitchen KDS)", "Màn hình điều phối theo trạng thái,\nChuyển tiến độ nấu/lên món", 7.4),
        ("Quản Trị Viên (Admin Portal)", "Quản lý món, sơ đồ bàn, QR,\nThống kê doanh thu, tài khoản", 10.5)
    ]
    for c_title, c_desc, cx in clients:
        c_box = patches.FancyBboxPatch((cx, 7.0), 2.9, 1.0, boxstyle="round,pad=0.05,rounding_size=0.1",
                                       edgecolor="#0369A1", facecolor="#FFFFFF", linewidth=1.0)
        ax.add_patch(c_box)
        ax.text(cx + 1.45, 7.7, c_title, fontsize=8, fontweight='bold', color="#0C4A6E", ha='center')
        ax.text(cx + 1.45, 7.3, c_desc, fontsize=6.5, color="#334155", ha='center', va='center')

    # REST API ARROWS
    ax.annotate("", xy=(7.0, 5.8), xytext=(7.0, 6.8),
                arrowprops=dict(arrowstyle="<->,head_width=0.3,head_length=0.4", color="#475569", lw=2))
    ax.text(7.2, 6.3, "HTTP / REST API (JSON) + JWT Bearer Token", fontsize=8.5, color="#1E293B", fontweight='bold')

    # 2. MICROSERVICES BACKEND LAYER
    rect_backend = patches.FancyBboxPatch((0.6, 2.6), 12.8, 3.2, boxstyle="round,pad=0.1,rounding_size=0.15",
                                          edgecolor="#059669", facecolor="#ECFDF5", linewidth=1.5)
    ax.add_patch(rect_backend)
    ax.text(1.0, 5.4, "BACKEND MICROSERVICES LAYER (Java 17 / Spring Boot 3.4)", fontsize=10, fontweight='bold', color="#047857")

    services = [
        ("auth-user-service (:8081)", [
            "Spring Security 6 + JWT",
            "Google OAuth2 Login",
            "Quản lý Tài khoản & Phân quyền",
            "Mã hóa mật khẩu BCrypt"
        ], 1.2),
        ("catalog-table-service (:8082)", [
            "Quản lý 22 Món ăn Việt Nam",
            "Quản lý Sơ đồ bàn & Trạng thái",
            "Sinh mã QR động với ZXing",
            "Upload ảnh Cloudinary API"
        ], 5.3),
        ("booking-order-service (:8083)", [
            "Quản lý Đơn đặt bàn & Gọi món",
            "Thanh toán VNPAY (HMAC-SHA512)",
            "Gửi hóa đơn/OTP Gmail SMTP",
            "Xuất hóa đơn PDF với OpenPDF",
            "Trợ lý AI Gemini tư vấn mâm cơm"
        ], 9.4)
    ]

    for s_title, s_feats, sx in services:
        s_box = patches.FancyBboxPatch((sx, 2.8), 3.4, 2.3, boxstyle="round,pad=0.05,rounding_size=0.1",
                                       edgecolor="#059669", facecolor="#FFFFFF", linewidth=1.2)
        ax.add_patch(s_box)
        ax.text(sx + 1.7, 4.8, s_title, fontsize=8.5, fontweight='bold', color="#065F46", ha='center')
        sy = 4.4
        for feat in s_feats:
            ax.text(sx + 0.2, sy, "- " + feat, fontsize=7, color="#1F2937")
            sy -= 0.35

    # 3. DATABASE & EXTERNAL SERVICES LAYER
    rect_db = patches.FancyBboxPatch((0.6, 0.4), 6.0, 1.8, boxstyle="round,pad=0.1,rounding_size=0.15",
                                     edgecolor="#4F46E5", facecolor="#EEF2FF", linewidth=1.5)
    ax.add_patch(rect_db)
    ax.text(0.9, 1.9, "DATABASE LAYER (Spring Data JPA / Hibernate)", fontsize=9, fontweight='bold', color="#4338CA")
    ax.text(0.9, 1.4, "- Local/Test: H2 In-Memory Database (Isolated per service)\n- Production: TiDB Cloud Serverless (MySQL Compatible / SSL)", fontsize=7.5, color="#1E1B4B")

    rect_ext = patches.FancyBboxPatch((7.4, 0.4), 6.0, 1.8, boxstyle="round,pad=0.1,rounding_size=0.15",
                                      edgecolor="#D97706", facecolor="#FFFBEB", linewidth=1.5)
    ax.add_patch(rect_ext)
    ax.text(7.7, 1.9, "THIRD-PARTY SERVICES (Tích Hợp Bên Thứ Ba)", fontsize=9, fontweight='bold', color="#B45309")
    ax.text(7.7, 1.4, "- VNPAY: Cổng thanh toán trực tuyến (Sandbox IPN callback)\n- Cloudinary: CDN lưu trữ hình ảnh món ăn trực tuyến\n- Google AI Gemini: Tư vấn mâm cơm gia đình Bếp Việt\n- Google OAuth2 & Gmail SMTP: Đăng nhập và gửi email", fontsize=7.5, color="#78350F")

    # Connections
    ax.annotate("", xy=(3.6, 2.2), xytext=(3.6, 2.6),
                arrowprops=dict(arrowstyle="<->,head_width=0.25,head_length=0.3", color="#4338CA", lw=1.5))
    ax.annotate("", xy=(10.4, 2.2), xytext=(10.4, 2.6),
                arrowprops=dict(arrowstyle="<->,head_width=0.25,head_length=0.3", color="#B45309", lw=1.5))

    ax.set_xlim(0, 14)
    ax.set_ylim(0.2, 9.0)
    plt.tight_layout()
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    plt.close()
    print(f"Generated Architecture Diagram: {output_path}")

def generate_placeholder_image(output_path, title, screen_name):
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    width, height = 1200, 675
    image = Image.new('RGB', (width, height), color='#F1F5F9')
    draw = ImageDraw.Draw(image)
    draw.rectangle([(10, 10), (width - 10, height - 10)], outline='#94A3B8', width=3)
    draw.rectangle([(10, 10), (width - 10, 80)], fill='#1E293B')
    draw.ellipse([(30, 35), (50, 55)], fill='#EF4444')
    draw.ellipse([(65, 35), (85, 55)], fill='#F59E0B')
    draw.ellipse([(100, 35), (120, 55)], fill='#10B981')
    try:
        font_title = ImageFont.truetype("arial.ttf", 26)
        font_sub = ImageFont.truetype("arial.ttf", 20)
        font_body = ImageFont.truetype("arial.ttf", 22)
    except Exception:
        font_title = ImageFont.load_default()
        font_sub = ImageFont.load_default()
        font_body = ImageFont.load_default()
    draw.text((150, 32), f"SmartOrder System - {screen_name}", fill='#F8FAFC', font=font_title)
    draw.rectangle([(150, 180), (width - 150, height - 120)], fill='#FFFFFF', outline='#CBD5E1', width=2)
    draw.text((width / 2, 260), title, fill='#0F172A', font=font_title, anchor='mm')
    draw.text((width / 2, 320), f"[ HÌNH ẢNH MINH HỌA GIAO DIỆN: {screen_name} ]", fill='#2563EB', font=font_body, anchor='mm')
    draw.text((width / 2, 380), "Giao diện chính xác của hệ thống SmartOrder Bếp Việt", fill='#64748B', font=font_sub, anchor='mm')
    draw.text((width / 2, 430), "Chụp từ máy tính / trình duyệt thực tế và thay thế vào vị trí này", fill='#94A3B8', font=font_sub, anchor='mm')
    image.save(output_path, quality=95)
    print(f"Generated placeholder image: {output_path}")

if __name__ == '__main__':
    generate_erd_diagram()
    generate_architecture_diagram()
