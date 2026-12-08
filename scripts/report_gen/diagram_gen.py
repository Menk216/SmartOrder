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
            'title': 'USERS (auth_db • :8081)',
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
            'title': 'DINING_TABLES (catalog_db • :8082)',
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
            'title': 'MENU_ITEMS (catalog_db • :8082)',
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
            'title': 'RESERVATION_ORDERS (booking_db • :8083)',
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
            'title': 'ORDER_ITEMS (booking_db • :8083)',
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
    fig, ax = plt.subplots(figsize=(14.5, 10.2), dpi=300)
    ax.set_facecolor('#F8FAFC')
    fig.patch.set_facecolor('#F8FAFC')
    ax.axis('off')

    # 1. CLIENT LAYER
    rect_client = patches.FancyBboxPatch((0.6, 8.1), 13.3, 1.75, boxstyle="round,pad=0.1,rounding_size=0.15",
                                         edgecolor="#0284C7", facecolor="#E0F2FE", linewidth=1.5)
    ax.add_patch(rect_client)
    ax.text(0.95, 9.52, "CLIENT LAYER (React 19 + TypeScript + Vite + Tailwind CSS + @stomp/stompjs)", fontsize=9.8, fontweight='bold', color="#0369A1")

    clients = [
        ("Khách Hàng (Customer Web)", "Trang chủ, Menu, Sơ đồ bàn,\nĐặt bàn, Giỏ hàng, VNPAY", 0.95),
        ("Khách Tại Bàn (QR Code)", "Quét QR gọi món tại bàn,\nXem menu từ Redis Cache", 4.18),
        ("Nhân Viên Bếp & Bàn (Realtime)", "Bếp KDS & Sơ đồ bàn đồng bộ\ntức thời qua WebSocket STOMP", 7.41),
        ("Quản Trị Viên (Admin Portal)", "Quản lý món, sơ đồ bàn, QR,\nThống kê doanh thu, tài khoản", 10.64)
    ]
    for c_title, c_desc, cx in clients:
        c_box = patches.FancyBboxPatch((cx, 8.28), 2.95, 1.0, boxstyle="round,pad=0.05,rounding_size=0.1",
                                       edgecolor="#0369A1", facecolor="#FFFFFF", linewidth=1.0)
        ax.add_patch(c_box)
        ax.text(cx + 1.475, 8.95, c_title, fontsize=7.8, fontweight='bold', color="#0C4A6E", ha='center')
        ax.text(cx + 1.475, 8.56, c_desc, fontsize=6.5, color="#334155", ha='center', va='center')

    # ARROW CLIENT -> API GATEWAY
    ax.annotate("", xy=(7.25, 7.38), xytext=(7.25, 8.05),
                arrowprops=dict(arrowstyle="<->,head_width=0.28,head_length=0.35", color="#334155", lw=1.8))
    ax.text(7.50, 7.68, "HTTPS REST API + WebSocket STOMP (/api/v1/realtime) + JWT Bearer", fontsize=8.0, color="#1E293B", fontweight='bold')

    # 2. API GATEWAY & SERVICE DISCOVERY LAYER
    rect_gw = patches.FancyBboxPatch((0.6, 6.25), 9.2, 1.05, boxstyle="round,pad=0.08,rounding_size=0.14",
                                     edgecolor="#7C3AED", facecolor="#F3E8FF", linewidth=1.5)
    ax.add_patch(rect_gw)
    ax.text(0.95, 7.02, "API GATEWAY LAYER - api-gateway (:8080) (Spring Cloud Gateway WebFlux)", fontsize=9.2, fontweight='bold', color="#6D28D9")
    ax.text(0.95, 6.56, "lb:// Dynamic Routing | Edge JWT Auth | Redis Rate Limit | Resilience4j CB Fallback | InternalBlock", fontsize=7.0, color="#4C1D95")

    rect_eur = patches.FancyBboxPatch((10.1, 6.25), 3.8, 1.05, boxstyle="round,pad=0.08,rounding_size=0.14",
                                      edgecolor="#0F766E", facecolor="#CCFBF1", linewidth=1.5)
    ax.add_patch(rect_eur)
    ax.text(10.32, 7.02, "SERVICE REGISTRY (:8761)", fontsize=8.8, fontweight='bold', color="#115E59")
    ax.text(10.32, 6.56, "Netflix Eureka Server\nĐăng ký & Heartbeat 4 Services", fontsize=7.0, color="#134E4A", va='center')

    ax.annotate("", xy=(10.05, 6.77), xytext=(9.85, 6.77),
                arrowprops=dict(arrowstyle="<->,head_width=0.18,head_length=0.22", color="#0F766E", lw=1.4))

    # ARROW GATEWAY -> MICROSERVICES
    for sx_mid in (2.95, 7.25, 11.55):
        ax.annotate("", xy=(sx_mid, 5.58), xytext=(sx_mid, 6.22),
                    arrowprops=dict(arrowstyle="<->,head_width=0.24,head_length=0.3", color="#6D28D9", lw=1.5))

    # 3. MICROSERVICES BACKEND LAYER
    rect_backend = patches.FancyBboxPatch((0.6, 2.7), 13.3, 2.85, boxstyle="round,pad=0.1,rounding_size=0.15",
                                          edgecolor="#059669", facecolor="#ECFDF5", linewidth=1.5)
    ax.add_patch(rect_backend)
    ax.text(0.95, 5.25, "BACKEND MICROSERVICES LAYER (Java 17 / Spring Boot 3.4)", fontsize=9.8, fontweight='bold', color="#047857")

    services = [
        ("auth-user-service (:8081)", [
            "Spring Security 6 + JWT HS256",
            "Google OAuth2 Login",
            "Quản lý Tài khoản & RBAC",
            "Mã hóa mật khẩu BCrypt"
        ], 0.95),
        ("catalog-table-service (:8082)", [
            "Quản lý 22 Món & 10 Bàn ăn",
            "Redis Menu Cache + Fallback",
            "TablesPublisher + OutboxRelay",
            "ZXing QR + Cloudinary + Gemini AI"
        ], 5.25),
        ("booking-order-service (:8083)", [
            "Đặt bàn (TableReservationLock)",
            "STOMP + OrdersPub + OutboxRelay",
            "@LoadBalanced + Resilience4j CB",
            "InternalTokenProvider + VNPAY/PDF"
        ], 9.55)
    ]

    for s_title, s_feats, sx in services:
        s_box = patches.FancyBboxPatch((sx, 2.88), 3.9, 2.15, boxstyle="round,pad=0.05,rounding_size=0.1",
                                       edgecolor="#059669", facecolor="#FFFFFF", linewidth=1.2)
        ax.add_patch(s_box)
        ax.text(sx + 1.95, 4.74, s_title, fontsize=8.4, fontweight='bold', color="#065F46", ha='center')
        sy = 4.35
        for feat in s_feats:
            ax.text(sx + 0.18, sy, "- " + feat, fontsize=6.9, color="#1F2937")
            sy -= 0.36

    # Inter-service RestClient arrow (:8083 <-> :8082) via LoadBalancer + CB
    ax.annotate("", xy=(9.15, 3.95), xytext=(9.55, 3.95),
                arrowprops=dict(arrowstyle="<->,head_width=0.18,head_length=0.22", color="#B91C1C", lw=1.4))

    # Eureka registration line (Service Registry <-> Microservices)
    ax.annotate("", xy=(11.9, 5.58), xytext=(11.9, 6.22),
                arrowprops=dict(arrowstyle="<->,head_width=0.22,head_length=0.28", color="#0F766E", lw=1.4, ls="--"))

    # 4. DATABASE PER SERVICE, CACHE, BROKER & EXTERNAL SERVICES LAYER
    rect_db = patches.FancyBboxPatch((0.6, 0.35), 4.25, 1.85, boxstyle="round,pad=0.1,rounding_size=0.15",
                                     edgecolor="#4F46E5", facecolor="#EEF2FF", linewidth=1.5)
    ax.add_patch(rect_db)
    ax.text(0.85, 1.90, "DATABASE PER SERVICE & REDIS CACHE", fontsize=8.4, fontweight='bold', color="#4338CA")
    ax.text(0.85, 1.18, "- 3 DB Độc lập: auth_db / catalog_db / booking_db\n- Transactional Outbox: bảng realtime_outbox\n- Docker: MySQL 8.0 | Test: H2 | Cloud: TiDB SSL\n- Redis 7: Menu Cache (TTL + Fallback)", fontsize=7.0, color="#1E1B4B", va='center')

    rect_mq = patches.FancyBboxPatch((5.15, 0.35), 4.15, 1.85, boxstyle="round,pad=0.1,rounding_size=0.15",
                                     edgecolor="#DB2777", facecolor="#FDF2F8", linewidth=1.5)
    ax.add_patch(rect_mq)
    ax.text(5.40, 1.90, "MESSAGE BROKER (RabbitMQ)", fontsize=8.8, fontweight='bold', color="#BE185D")
    ax.text(5.40, 1.22, "- AMQP + STOMP + Publisher Confirm\n- OutboxRelay Retry Backoff (2s-5m)\n- /topic/smartorder.tables.changed\n- /topic/smartorder.orders.changed", fontsize=7.0, color="#831843", va='center')

    rect_ext = patches.FancyBboxPatch((9.60, 0.35), 4.30, 1.85, boxstyle="round,pad=0.1,rounding_size=0.15",
                                      edgecolor="#D97706", facecolor="#FFFBEB", linewidth=1.5)
    ax.add_patch(rect_ext)
    ax.text(9.85, 1.90, "THIRD-PARTY SERVICES", fontsize=8.8, fontweight='bold', color="#B45309")
    ax.text(9.85, 1.22, "- VNPAY (HMAC-SHA512 + IPN)\n- Cloudinary CDN (Ảnh món ăn)\n- Google AI Gemini (Tư vấn món)\n- Google OAuth2 & Gmail SMTP", fontsize=7.1, color="#78350F", va='center')

    # Connections to bottom layer
    for bx in (2.7, 7.25, 11.75):
        ax.annotate("", xy=(bx, 2.25), xytext=(bx, 2.68),
                    arrowprops=dict(arrowstyle="<->,head_width=0.22,head_length=0.28", color="#475569", lw=1.4))

    ax.set_xlim(0, 14.5)
    ax.set_ylim(0.15, 10.1)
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
