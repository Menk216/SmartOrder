package com.restaurant.booking.service;

import com.restaurant.booking.client.CatalogTableClient;
import com.restaurant.booking.dto.*;
import com.restaurant.booking.entity.*;
import com.restaurant.booking.exception.CatalogServiceUnavailableException;
import com.restaurant.booking.realtime.OrdersPublisher.OrdersChanged;
import com.restaurant.booking.repository.ReservationOrderRepository;
import com.restaurant.booking.repository.TableReservationLockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingOrderService {

    private static final Duration RESERVATION_TIME_TOLERANCE = Duration.ofMinutes(5);
    private static final Duration RESERVATION_WINDOW = Duration.ofHours(2);
    static final List<OrderStatus> ACTIVE_DINING = List.of(OrderStatus.PREPARING, OrderStatus.SERVED);
    static final List<OrderStatus> OPEN_RESERVATIONS = List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED);


    private final ReservationOrderRepository orderRepository;
    private final TableReservationLockRepository lockRepository;
    private final CatalogTableClient catalogTableClient;
    private final EmailNotificationService emailNotificationService;
    private final ApplicationEventPublisher events;

    @Transactional
    public OrderDto createOrder(Long userId, CreateOrderRequest request) {
        Instant reservationTime = request.getReservationTime();
        if (reservationTime == null) {
            throw new IllegalArgumentException("Thời gian đặt bàn không được để trống.");
        }
        if (reservationTime.isBefore(Instant.now().minus(RESERVATION_TIME_TOLERANCE))) {
            throw new IllegalArgumentException("Thời gian đặt bàn đã qua. Vui lòng chọn giờ khác.");
        }

        lockRepository.acquire(request.getTableId());

        // 1. Kiểm tra chống trùng lịch đặt bàn trên cùng 1 bàn trong khoảng +/- 2 giờ
        Instant startTime = reservationTime.minus(RESERVATION_WINDOW);
        Instant endTime = reservationTime.plus(RESERVATION_WINDOW);

        boolean hasConflict = orderRepository.existsConflictingReservation(request.getTableId(), startTime, endTime);
        if (hasConflict) {
            throw new IllegalArgumentException("Bàn ăn này đã có khách đặt trong khoảng thời gian này (trùng lặp trong vòng 2 giờ). Vui lòng chọn bàn khác hoặc khung giờ khác.");
        }

        // 2. Lấy thông tin bàn ăn từ Catalog Table Service và kiểm tra tính hợp lệ
        CatalogTableClient.TableInfo tableInfo;
        try {
            tableInfo = catalogTableClient.getTable(request.getTableId());
        } catch (CatalogServiceUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Không thể lấy thông tin bàn ăn ID {}: {}", request.getTableId(), ex.getMessage());
            throw new IllegalArgumentException("Không tìm thấy bàn ăn ID: " + request.getTableId());
        }

        if (tableInfo == null) {
            throw new IllegalArgumentException("Không tìm thấy bàn ăn ID: " + request.getTableId());
        }

        String tableNumber = (tableInfo.getTableNumber() != null && !tableInfo.getTableNumber().isBlank())
                ? tableInfo.getTableNumber()
                : "Bàn " + request.getTableId();

        // Kiểm tra sức chứa của bàn
        if (tableInfo.getCapacity() > 0 && request.getPartySize() > tableInfo.getCapacity()) {
            throw new IllegalArgumentException("Bàn " + tableNumber + " có sức chứa tối đa " + tableInfo.getCapacity()
                    + " người, không đủ cho đoàn " + request.getPartySize() + " khách.");
        }

        // Kiểm tra trạng thái của bàn
        if ("OCCUPIED".equalsIgnoreCase(tableInfo.getStatus()) && isNearCurrentService(reservationTime)) {
            throw new IllegalArgumentException("Bàn " + tableNumber + " hiện đang có khách ngồi (OCCUPIED). Vui lòng chọn bàn khác.");
        }

        // 3. Sinh mã đơn đặt bàn độc nhất không bao giờ trùng lặp
        String uniqueSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        String orderCode = "BV" + DateTimeFormatter.ofPattern("yyMMdd").withZone(ZoneId.of("Asia/Ho_Chi_Minh")).format(Instant.now()) + uniqueSuffix;

        String resolvedCustomerName = (request.getCustomerName() != null && !request.getCustomerName().trim().isEmpty())
                ? request.getCustomerName().trim()
                : "Khách hàng";
        String resolvedCustomerPhone = (request.getCustomerPhone() != null && !request.getCustomerPhone().trim().isEmpty())
                ? request.getCustomerPhone().trim()
                : "Chưa cung cấp";

        ReservationOrder order = ReservationOrder.builder()
                .orderCode(orderCode)
                .userId(userId)
                .customerName(resolvedCustomerName)
                .customerEmail(request.getCustomerEmail() != null ? request.getCustomerEmail().trim() : "")
                .customerPhone(resolvedCustomerPhone)
                .tableId(request.getTableId())
                .tableNumber(tableNumber)
                .reservationTime(reservationTime)
                .partySize(request.getPartySize())
                .status(OrderStatus.PENDING)
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : PaymentMethod.VNPAY)
                .paymentStatus(PaymentStatus.UNPAID)
                .note(request.getNote())
                .totalAmount(BigDecimal.ZERO)
                .emailSent(false)
                .build();

        if (request.getItems() != null) {
            addItems(order, request.getItems());
        }

        // 5. Lưu đơn hàng vào CSDL
        ReservationOrder savedOrder = orderRepository.save(order);

        // Cập nhật trạng thái bàn sang RESERVED
        boolean tableStatusUpdated = false;
        try {
            tableStatusUpdated = "OCCUPIED".equalsIgnoreCase(tableInfo.getStatus())
                    || catalogTableClient.updateTableStatus(savedOrder.getTableId(), "RESERVED");
        } catch (Exception ex) {
            log.warn("Không thể cập nhật trạng thái bàn sang RESERVED: {}", ex.getMessage());
        }

        // 6. Gửi email xác nhận cho khách hàng
        try {
            boolean sent = emailNotificationService.sendReservationConfirmationEmail(savedOrder);
            if (sent) {
                savedOrder.setEmailSent(true);
                orderRepository.save(savedOrder);
            }
        } catch (Exception ex) {
            log.warn("Gửi email xác nhận không thành công: {}", ex.getMessage());
        }

        events.publishEvent(new OrdersChanged());
        OrderDto dto = toDto(savedOrder);
        dto.setTableStatusUpdated(tableStatusUpdated);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<Long> getUnavailableTableIds(Instant reservationTime) {
        if (reservationTime.isBefore(Instant.now().minus(RESERVATION_TIME_TOLERANCE))) {
            throw new IllegalArgumentException("Vui lòng chọn giờ dùng bữa hiện tại hoặc trong tương lai.");
        }
        var unavailableIds = new LinkedHashSet<>(orderRepository.findConflictingTableIds(
                reservationTime.minus(RESERVATION_WINDOW), reservationTime.plus(RESERVATION_WINDOW)));
        if (isNearCurrentService(reservationTime)) {
            unavailableIds.addAll(catalogTableClient.getOccupiedTableIds());
        }
        return List.copyOf(unavailableIds);
    }

    private boolean isNearCurrentService(Instant reservationTime) {
        return !reservationTime.isAfter(Instant.now().plus(RESERVATION_WINDOW));
    }

    @Transactional
    public OrderDto appendItems(Long orderId, Long userId, boolean staff, List<CreateOrderItemRequest> items) {
        ReservationOrder order = getOrderForUpdate(orderId);
        if (!staff && !order.getUserId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền thêm món vào đơn này.");
        }
        if (order.getCheckedInAt() == null && !ACTIVE_DINING.contains(order.getStatus())) {
            throw new IllegalStateException("Vui lòng nhờ nhân viên xác nhận nhận bàn trước khi gọi thêm món.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED
                || order.getPaymentStatus() == PaymentStatus.PAID || hasActivePayment(order)) {
            throw new IllegalStateException("Không thể thêm món khi đơn đã kết thúc, đã thanh toán hoặc đang thanh toán.");
        }
        addItems(order, items);
        if (order.getStatus() == OrderStatus.SERVED) {
            order.setStatus(OrderStatus.PREPARING);
        }
        events.publishEvent(new OrdersChanged());
        return toDto(order);
    }

    private void addItems(ReservationOrder order, List<CreateOrderItemRequest> items) {
        BigDecimal total = order.getTotalAmount();
        for (CreateOrderItemRequest itemReq : items) {
            CatalogTableClient.MenuItemInfo menuInfo = catalogTableClient.getMenuItem(itemReq.getMenuItemId());
            if (menuInfo == null) {
                throw new IllegalArgumentException("Không tìm thấy món ăn ID: " + itemReq.getMenuItemId());
            }

            // Kiểm tra trạng thái món ăn có còn phục vụ hay không
            if (menuInfo.getStatus() == null || !"AVAILABLE".equalsIgnoreCase(menuInfo.getStatus())) {
                String statusMsg = (menuInfo.getStatus() != null && "OUT_OF_STOCK".equalsIgnoreCase(menuInfo.getStatus()))
                        ? "đã hết món"
                        : "ngừng phục vụ";
                throw new IllegalArgumentException("Món ăn '" + menuInfo.getName() + "' hiện " + statusMsg + ". Vui lòng chọn món khác.");
            }

            BigDecimal unitPrice = menuInfo.getPrice();
            if (unitPrice == null || unitPrice.signum() <= 0) {
                throw new IllegalArgumentException("Món ăn chưa có giá hợp lệ: " + menuInfo.getName());
            }
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity()));

            OrderItem orderItem = OrderItem.builder()
                    .menuItemId(itemReq.getMenuItemId())
                    .menuItemName(menuInfo.getName())
                    .unitPrice(unitPrice)
                    .quantity(itemReq.getQuantity())
                    .subtotal(subtotal)
                    .note(itemReq.getNote())
                    .build();

            order.addItem(orderItem);
            total = total.add(subtotal);
        }
        order.setTotalAmount(total);
    }

    @Transactional
    public OrderDto checkIn(Long orderId) {
        ReservationOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Chỉ có thể nhận bàn sau khi xác nhận đơn đặt bàn.");
        }
        if (order.getCheckedInAt() != null) return toDto(order);
        Instant now = Instant.now();
        if (order.getReservationTime().isAfter(now.plus(RESERVATION_TIME_TOLERANCE))) {
            throw new IllegalStateException("Giờ nhận bàn chưa đến.");
        }
        lockRepository.acquire(order.getTableId());
        if (orderRepository.existsByTableIdAndStatusInAndIdNot(order.getTableId(), ACTIVE_DINING, orderId)
                || orderRepository.existsByTableIdAndCheckedInAtIsNotNullAndStatusInAndIdNot(
                        order.getTableId(), OPEN_RESERVATIONS, orderId)) {
            throw new IllegalStateException("Bàn đang phục vụ một đơn khác.");
        }
        if (!catalogTableClient.updateTableStatus(order.getTableId(), "OCCUPIED")) {
            throw new CatalogServiceUnavailableException("Chưa thể cập nhật bàn. Vui lòng thử nhận bàn lại.", null);
        }
        order.setCheckedInAt(now);
        events.publishEvent(new OrdersChanged());
        return toDto(order);
    }

    private ReservationOrder getOrderForUpdate(Long orderId) {
        return orderRepository.findForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng ID: " + orderId));
    }

    static boolean hasActivePayment(ReservationOrder order) {
        return order.getPaymentExpiresAt() != null && order.getPaymentExpiresAt().isAfter(Instant.now());
    }

    static boolean refreshTableAfterClosing(ReservationOrderRepository orders, CatalogTableClient catalog,
                                             ReservationOrder order) {
        Long tableId = order.getTableId();
        if (orders.existsByTableIdAndStatusInAndIdNot(tableId, ACTIVE_DINING, order.getId())
                || orders.existsByTableIdAndCheckedInAtIsNotNullAndStatusInAndIdNot(
                        tableId, OPEN_RESERVATIONS, order.getId())) {
            return true;
        }
        String status = orders.existsByTableIdAndStatusInAndReservationTimeAfter(
                tableId, OPEN_RESERVATIONS, Instant.now().minus(RESERVATION_WINDOW)) ? "RESERVED" : "AVAILABLE";
        return catalog.updateTableStatus(tableId, status);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getCustomerOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long orderId, Long userId) {
        ReservationOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng ID: " + orderId));

        if (userId != null && !order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Quyền truy cập đơn hàng bị từ chối");
        }

        return toDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getStaffOrders(OrderStatus status) {
        List<ReservationOrder> orders;
        if (status != null) {
            orders = orderRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            orders = orderRepository.findAll(org.springframework.data.domain.Sort.by(
                    org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        }
        return orders.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, OrderStatus newStatus) {
        ReservationOrder order = getOrderForUpdate(orderId);

        OrderStatus oldStatus = order.getStatus();

        if (oldStatus == OrderStatus.COMPLETED || oldStatus == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Đơn hàng đã kết thúc (" + oldStatus + "), không thể thay đổi trạng thái.");
        }

        if (newStatus == OrderStatus.COMPLETED && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException("Không thể hoàn tất đơn hàng khi chưa thanh toán (PaymentStatus phải là PAID). Vui lòng xác nhận thanh toán tiền mặt hoặc VNPay trước.");
        }

        if (!isValidStatusTransition(oldStatus, newStatus)) {
            throw new IllegalStateException("Không thể chuyển trạng thái đơn hàng từ " + oldStatus + " sang " + newStatus);
        }

        if (newStatus == OrderStatus.CANCELLED && hasActivePayment(order)) {
            throw new IllegalStateException("Đơn đang thanh toán qua VNPAY. Vui lòng đợi giao dịch kết thúc.");
        }
        if (newStatus == OrderStatus.PREPARING && oldStatus == OrderStatus.CONFIRMED && order.getCheckedInAt() == null) {
            throw new IllegalStateException("Vui lòng xác nhận khách đã nhận bàn trước khi chuyển đơn vào bếp.");
        }
        boolean closing = newStatus == OrderStatus.COMPLETED || newStatus == OrderStatus.CANCELLED;
        if (closing) lockRepository.acquire(order.getTableId());
        order.setStatus(newStatus);
        ReservationOrder updated = orderRepository.save(order);
        boolean tableStatusUpdated = true;
        if (closing) {
            tableStatusUpdated = refreshTableAfterClosing(orderRepository, catalogTableClient, updated);
        }
        events.publishEvent(new OrdersChanged());
        OrderDto dto = toDto(updated);
        dto.setTableStatusUpdated(tableStatusUpdated);
        return dto;
    }

    private boolean isValidStatusTransition(OrderStatus from, OrderStatus to) {
        if (from == to) return true;
        if (to == OrderStatus.CANCELLED) return true;
        return switch (from) {
            case PENDING -> to == OrderStatus.CONFIRMED;
            case CONFIRMED -> to == OrderStatus.PREPARING;
            case PREPARING -> to == OrderStatus.SERVED;
            case SERVED -> to == OrderStatus.COMPLETED;
            default -> false;
        };
    }

    @Transactional
    public OrderDto payCash(Long orderId) {
        ReservationOrder order = getOrderForUpdate(orderId);

        if (order.getStatus() != OrderStatus.SERVED || order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Chỉ có thể thu tiền cho đơn đã phục vụ và chưa được thanh toán.");
        }
        if (hasActivePayment(order)) {
            throw new IllegalStateException("Đơn đang thanh toán qua VNPAY. Vui lòng đợi giao dịch kết thúc.");
        }
        lockRepository.acquire(order.getTableId());
        order.setPaymentMethod(PaymentMethod.CASH);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(Instant.now());
        order.setStatus(OrderStatus.COMPLETED);
        ReservationOrder updated = orderRepository.save(order);
        boolean tableStatusUpdated = refreshTableAfterClosing(orderRepository, catalogTableClient, updated);
        events.publishEvent(new OrdersChanged());
        OrderDto dto = toDto(updated);
        dto.setTableStatusUpdated(tableStatusUpdated);
        return dto;
    }


    public OrderDto toDto(ReservationOrder order) {
        List<OrderItemDto> itemDtos = null;
        if (order.getItems() != null) {
            itemDtos = order.getItems().stream().map(item -> OrderItemDto.builder()
                    .id(item.getId())
                    .menuItemId(item.getMenuItemId())
                    .menuItemName(item.getMenuItemName())
                    .unitPrice(item.getUnitPrice())
                    .quantity(item.getQuantity())
                    .subtotal(item.getSubtotal())
                    .note(item.getNote())
                    .build()).collect(Collectors.toList());
        }

        return OrderDto.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .userId(order.getUserId())
                .customerName(order.getCustomerName())
                .customerEmail(order.getCustomerEmail())
                .customerPhone(order.getCustomerPhone())
                .tableId(order.getTableId())
                .tableNumber(order.getTableNumber())
                .reservationTime(order.getReservationTime())
                .checkedInAt(order.getCheckedInAt())
                .partySize(order.getPartySize())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .vnpTxnRef(order.getVnpTxnRef())
                .vnpTransactionNo(order.getVnpTransactionNo())
                .paidAt(order.getPaidAt())
                .emailSent(order.isEmailSent())
                .note(order.getNote())
                .items(itemDtos)
                .createdAt(order.getCreatedAt())
                .build();
    }
}
