import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

public class SeedReportData {
    private static final ZoneId RESTAURANT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String PREFIX = "DEMO-REPORT-";
    private static final String NOTE = "Dữ liệu mẫu cho báo cáo đồ án.";
    private static final Set<String> ONGOING = Set.of("PENDING", "CONFIRMED", "PREPARING", "SERVED");
    private static final List<String> WORKFLOW = List.of("PENDING", "CONFIRMED", "PREPARING", "SERVED", "CANCELLED");

    record Customer(long id, String name, String email, String phone) {}
    record Table(long id, String number, int capacity, String status) {}
    record MenuItem(long id, String name, BigDecimal price) {}
    record Line(MenuItem item, int quantity) {
        BigDecimal subtotal() { return item.price.multiply(BigDecimal.valueOf(quantity)); }
    }
    record Scenario(String code, Table table, int guests, Instant created, Instant reservation,
                    String status, String paymentMethod, List<Line> lines) {
        boolean paid() { return status.equals("COMPLETED"); }
        BigDecimal total() { return lines.stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add); }
    }

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2 || (args.length == 2 && !args[1].equals("--apply"))) {
            System.err.println("Cách dùng: SeedReportData.java <tài khoản khách mẫu> [--apply]");
            System.exit(2);
        }
        String authUrl = envOr("AUTH_DB_URL", "DB_URL");
        String authUser = envOr("AUTH_DB_USERNAME", "DB_USERNAME");
        String authPass = envOrDefault("AUTH_DB_PASSWORD", "DB_PASSWORD", "");
        String catalogUrl = envOr("CATALOG_DB_URL", "DB_URL");
        String catalogUser = envOr("CATALOG_DB_USERNAME", "DB_USERNAME");
        String catalogPass = envOrDefault("CATALOG_DB_PASSWORD", "DB_PASSWORD", "");
        String bookingUrl = envOr("BOOKING_DB_URL", "DB_URL");
        String bookingUser = envOr("BOOKING_DB_USERNAME", "DB_USERNAME");
        String bookingPass = envOrDefault("BOOKING_DB_PASSWORD", "DB_PASSWORD", "");

        try (Connection authDb = DriverManager.getConnection(authUrl, authUser, authPass);
             Connection catalogDb = DriverManager.getConnection(catalogUrl, catalogUser, catalogPass);
             Connection bookingDb = DriverManager.getConnection(bookingUrl, bookingUser, bookingPass)) {
            boolean apply = args.length == 2;
            catalogDb.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            bookingDb.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

            catalogDb.setAutoCommit(false);
            bookingDb.setAutoCommit(false);
            try {
                Customer customer = findCustomer(authDb, args[0]);
                List<Table> tables = findTables(catalogDb);
                List<MenuItem> menu = findMenu(catalogDb);
                Set<String> existing = findExisting(bookingDb, customer);
                List<Scenario> scenarios = plan(bookingDb, tables, menu, existing);
                List<Scenario> missing = scenarios.stream().filter(s -> !existing.contains(s.code)).toList();
                summarize(bookingDb, missing, existing.size(), tables.size(), menu.size(), apply);
                if (apply) {
                    List<Scenario> openOrders = missing.stream().filter(s -> ONGOING.contains(s.status)).toList();
                    for (long tableId : openOrders.stream().map(s -> s.table.id).sorted().toList()) {
                        lockTable(bookingDb, tableId);
                    }
                    for (Scenario order : missing) {
                        if (ONGOING.contains(order.status)) reserveDemoTable(catalogDb, bookingDb, order);
                        insertOrder(bookingDb, customer, order);
                    }
                    catalogDb.commit();
                    bookingDb.commit();
                    System.out.printf("Đã lưu %d đơn mẫu.%n", missing.size());
                } else {
                    catalogDb.rollback();
                    bookingDb.rollback();
                }
            } catch (Exception error) {
                catalogDb.rollback();
                bookingDb.rollback();
                throw error;
            }
        } catch (SQLException error) {
            System.err.printf("Seed thất bại hoặc chưa xác nhận được kết quả. Mã SQL: %s / %d.%n",
                    error.getSQLState(), error.getErrorCode());
            System.exit(1);
        } catch (IllegalStateException error) {
            System.err.println(error.getMessage());
            System.exit(1);
        }
    }

    private static String envOr(String primary, String fallback) {
        String value = System.getenv(primary);
        if (value != null && !value.isBlank()) return value;
        return requiredEnv(fallback);
    }

    private static String envOrDefault(String primary, String fallback, String defaultValue) {
        String value = System.getenv(primary);
        if (value != null) return value;
        String fb = System.getenv(fallback);
        return fb != null ? fb : defaultValue;
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Thiếu biến môi trường " + name + ".");
        return value;
    }

    private static Customer findCustomer(Connection db, String username) throws SQLException {
        try (PreparedStatement q = db.prepareStatement("""
                SELECT id, full_name, email, phone FROM users
                WHERE username = ? AND active = TRUE AND role = 'CUSTOMER' AND auth_provider = 'LOCAL'
                """)) {
            q.setString(1, username);
            try (ResultSet rows = q.executeQuery()) {
                if (!rows.next() || rows.getString("phone") == null || rows.getString("phone").isBlank()) {
                    throw new IllegalStateException("Cần tài khoản khách thử nghiệm nội bộ đang hoạt động và có số điện thoại.");
                }
                return new Customer(rows.getLong("id"), rows.getString("full_name"), rows.getString("email"),
                        rows.getString("phone"));
            }
        }
    }

    private static List<Table> findTables(Connection db) throws SQLException {
        try (Statement q = db.createStatement(); ResultSet rows = q.executeQuery("""
                SELECT id, table_number, capacity, status FROM dining_tables WHERE capacity >= 2 ORDER BY id
                """)) {
            List<Table> tables = new ArrayList<>();
            while (rows.next()) tables.add(new Table(rows.getLong(1), rows.getString(2), rows.getInt(3), rows.getString(4)));
            return tables;
        }
    }

    private static List<MenuItem> findMenu(Connection db) throws SQLException {
        try (Statement q = db.createStatement(); ResultSet rows = q.executeQuery("""
                SELECT id, name, price FROM menu_items WHERE status = 'AVAILABLE' AND price > 0 ORDER BY id
                """)) {
            List<MenuItem> menu = new ArrayList<>();
            while (rows.next()) menu.add(new MenuItem(rows.getLong(1), rows.getString(2), rows.getBigDecimal(3)));
            return menu;
        }
    }

    private static Set<String> findExisting(Connection db, Customer customer) throws SQLException {
        try (PreparedStatement q = db.prepareStatement("SELECT order_code, user_id FROM reservation_orders WHERE order_code LIKE ?")) {
            q.setString(1, PREFIX + "%");
            try (ResultSet rows = q.executeQuery()) {
                Set<String> existing = new HashSet<>();
                while (rows.next()) {
                    if (rows.getLong(2) != customer.id) {
                        throw new IllegalStateException("Bộ đơn mẫu hiện có thuộc tài khoản khác.");
                    }
                    existing.add(rows.getString(1));
                }
                return existing;
            }
        }
    }

    private static List<Scenario> plan(Connection db, List<Table> tables, List<MenuItem> menu, Set<String> existing)
            throws SQLException {
        if (tables.isEmpty() || menu.size() < 5) {
            throw new IllegalStateException("Cần ít nhất một bàn và năm món đang bán để tạo dữ liệu mẫu.");
        }
        LocalDate today = LocalDate.now(RESTAURANT_ZONE);
        Instant now = Instant.now();
        List<LocalDate> dates = List.of(today.minusMonths(3), today.minusMonths(2), today.minusMonths(1),
                today.minusDays(7), today.minusDays(4), today.minusDays(2), today.minusDays(1));
        List<Scenario> scenarios = new ArrayList<>();
        for (int day = 0; day < dates.size(); day++) {
            for (int i = 0; i < 2 + day % 3; i++) {
                int index = scenarios.size();
                Table table = tables.get(index % tables.size());
                Instant reservation = dates.get(day).atTime(11 + i * 2, 30).atZone(RESTAURANT_ZONE).toInstant();
                scenarios.add(new Scenario(PREFIX + "H" + (index + 1), table, guestCount(table, index),
                        reservation.minus(Duration.ofHours(2)), reservation, "COMPLETED", "CASH", lines(menu, index)));
            }
        }
        List<Table> freeTables = new ArrayList<>();
        if (WORKFLOW.stream().filter(ONGOING::contains).anyMatch(s -> !existing.contains(PREFIX + s))) {
            for (Table table : tables) {
                if (table.status.equals("AVAILABLE") && !hasOngoingOrder(db, table.id)) freeTables.add(table);
            }
        }
        Iterator<Table> candidates = freeTables.iterator();
        for (int i = 0; i < WORKFLOW.size(); i++) {
            String status = WORKFLOW.get(i);
            String code = PREFIX + status;
            if (existing.contains(code)) continue;
            Table table;
            if (ONGOING.contains(status)) {
                if (!candidates.hasNext()) throw new IllegalStateException("Không đủ bàn trống để seed luồng đơn đang phục vụ.");
                table = candidates.next();
            } else {
                table = tables.get(i % tables.size());
            }
            Instant reservation = switch (status) {
                case "PENDING" -> today.plusDays(1).atTime(18, 30).atZone(RESTAURANT_ZONE).toInstant();
                case "CANCELLED" -> now.minus(Duration.ofHours(4));
                default -> now.minus(Duration.ofMinutes(i * 12L));
            };
            Instant created = status.equals("PENDING") ? now : reservation.minus(Duration.ofHours(2));
            scenarios.add(new Scenario(code, table, guestCount(table, i), created, reservation, status,
                    status.equals("PENDING") ? "VNPAY" : "CASH", lines(menu, i + 1)));
        }
        return scenarios;
    }

    private static boolean hasOngoingOrder(Connection db, long tableId) throws SQLException {
        try (PreparedStatement q = db.prepareStatement("""
                SELECT 1 FROM reservation_orders WHERE table_id = ? AND status IN ('PENDING','CONFIRMED','PREPARING','SERVED') LIMIT 1
                """)) {
            q.setLong(1, tableId);
            try (ResultSet rows = q.executeQuery()) { return rows.next(); }
        }
    }

    private static int guestCount(Table table, int index) {
        return Math.min(table.capacity, 2 + index % 5);
    }

    private static List<Line> lines(List<MenuItem> menu, int index) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(menu.get(0), 2 + index % 5));
        for (int offset = 0; offset < 2 + index % 3; offset++) {
            lines.add(new Line(menu.get(1 + (index * 3 + offset) % (menu.size() - 1)), 1 + (index + offset) % 3));
        }
        return lines;
    }

    private static void summarize(Connection db, List<Scenario> missing, int existing, int tables, int menu, boolean apply)
            throws SQLException {
        try (Statement q = db.createStatement(); ResultSet current = q.executeQuery("""
                SELECT COUNT(*) FROM reservation_orders WHERE order_code NOT LIKE 'DEMO-REPORT-%'
                """)) {
            current.next();
            long paid = missing.stream().filter(Scenario::paid).count();
            BigDecimal revenue = missing.stream().filter(Scenario::paid).map(Scenario::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            System.out.printf("%s. Thực đơn: %d món đang bán. Sơ đồ: %d bàn. Đơn ngoài bộ seed: %d.%n",
                    apply ? "Áp dụng" : "Xem trước", menu, tables, current.getLong(1));
            System.out.printf("Đã có: %d đơn mẫu. Dự kiến thêm: %d đơn, %d đơn tiền mặt hoàn tất, %s VND doanh thu mẫu.%n",
                    existing, missing.size(), paid, revenue.toPlainString());
            missing.stream().filter(s -> ONGOING.contains(s.status))
                    .forEach(s -> System.out.printf("Bàn %s: %s.%n", s.table.number, s.status));
        }
    }

    private static void lockTable(Connection db, long tableId) throws SQLException {
        // Dùng khóa cùng ứng dụng để tuần tự hóa thao tác đặt bàn trong lúc seed.
        try (PreparedStatement lock = db.prepareStatement("""
                INSERT INTO table_reservation_locks (table_id, updated_at) VALUES (?, UTC_TIMESTAMP(6))
                ON DUPLICATE KEY UPDATE updated_at = UTC_TIMESTAMP(6)
                """)) {
            lock.setLong(1, tableId);
            lock.executeUpdate();
        }
    }

    private static void reserveDemoTable(Connection catalogDb, Connection bookingDb, Scenario scenario) throws SQLException {
        if (hasOngoingOrder(bookingDb, scenario.table.id)) {
            throw new IllegalStateException("Lịch của bàn " + scenario.table.number + " đã thay đổi. Hãy xem trước lại.");
        }
        try (PreparedStatement update = catalogDb.prepareStatement("""
                UPDATE dining_tables SET status = ?, updated_at = UTC_TIMESTAMP(6)
                WHERE id = ? AND status = 'AVAILABLE'
                """)) {
            update.setString(1, scenario.status.equals("PENDING") ? "RESERVED" : "OCCUPIED");
            update.setLong(2, scenario.table.id);
            if (update.executeUpdate() != 1) {
                throw new IllegalStateException("Trạng thái bàn " + scenario.table.number + " đã thay đổi. Hãy xem trước lại.");
            }
        }
    }

    private static void insertOrder(Connection db, Customer customer, Scenario order) throws SQLException {
        try (PreparedStatement write = db.prepareStatement("""
                INSERT INTO reservation_orders
                (order_code, user_id, customer_name, customer_email, customer_phone, table_id, table_number,
                 reservation_time, party_size, total_amount, status, payment_method, payment_status,
                 email_sent, note, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            write.setString(1, order.code);
            write.setLong(2, customer.id);
            write.setString(3, customer.name);
            write.setString(4, customer.email);
            write.setString(5, customer.phone);
            write.setLong(6, order.table.id);
            write.setString(7, order.table.number);
            write.setObject(8, LocalDateTime.ofInstant(order.reservation, ZoneOffset.UTC));
            write.setInt(9, order.guests);
            write.setBigDecimal(10, order.total());
            write.setString(11, order.status);
            write.setString(12, order.paymentMethod);
            write.setString(13, order.paid() ? "PAID" : "UNPAID");
            write.setString(14, NOTE);
            write.setObject(15, LocalDateTime.ofInstant(order.created, ZoneOffset.UTC));
            write.setObject(16, LocalDateTime.ofInstant(order.status.equals("PENDING") ? order.created : order.reservation, ZoneOffset.UTC));
            write.executeUpdate();
            try (ResultSet keys = write.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Không nhận được mã định danh đơn mẫu.");
                insertLines(db, keys.getLong(1), order.lines);
            }
        }
    }

    private static void insertLines(Connection db, long orderId, List<Line> lines) throws SQLException {
        try (PreparedStatement write = db.prepareStatement("""
                INSERT INTO order_items (order_id, menu_item_id, menu_item_name, unit_price, quantity, subtotal)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            for (Line line : lines) {
                write.setLong(1, orderId);
                write.setLong(2, line.item.id);
                write.setString(3, line.item.name);
                write.setBigDecimal(4, line.item.price);
                write.setInt(5, line.quantity);
                write.setBigDecimal(6, line.subtotal());
                write.addBatch();
            }
            write.executeBatch();
        }
    }
}
