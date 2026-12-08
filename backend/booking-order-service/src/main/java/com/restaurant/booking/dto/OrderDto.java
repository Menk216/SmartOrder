package com.restaurant.booking.dto;

import com.restaurant.booking.entity.OrderStatus;
import com.restaurant.booking.entity.PaymentMethod;
import com.restaurant.booking.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {

    private Long id;
    private String orderCode;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private Long tableId;
    private String tableNumber;
    private Instant reservationTime;
    private Instant checkedInAt;
    private int partySize;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private String vnpTxnRef;
    private String vnpTransactionNo;
    private Instant paidAt;
    private boolean emailSent;
    private String note;
    @Builder.Default
    private boolean tableStatusUpdated = true;
    private List<OrderItemDto> items;
    private Instant createdAt;
}
