package com.restaurant.booking.controller;

import com.restaurant.booking.dto.CreateOrderRequest;
import com.restaurant.booking.dto.AppendOrderItemsRequest;
import com.restaurant.booking.dto.OrderDto;
import com.restaurant.booking.service.BookingOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class BookingOrderController {

    private final BookingOrderService bookingOrderService;

    private Long getUserIdFromAuth(Authentication auth) {
        if (auth != null && auth.getCredentials() instanceof Long) {
            return (Long) auth.getCredentials();
        }
        throw new AccessDeniedException("Không xác định được tài khoản.");
    }

    @GetMapping("/table-availability")
    public ResponseEntity<List<Long>> getUnavailableTableIds(@RequestParam Instant reservationTime) {
        return ResponseEntity.ok(bookingOrderService.getUnavailableTableIds(reservationTime));
    }

    @PostMapping
    public ResponseEntity<OrderDto> createOrder(
            Authentication authentication,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        Long userId = getUserIdFromAuth(authentication);
        OrderDto order = bookingOrderService.createOrder(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderDto>> getMyOrders(Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<OrderDto> orders = bookingOrderService.getCustomerOrders(userId);
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDto> getOrderById(
            Authentication authentication,
            @PathVariable Long id
    ) {
        Long userId = getUserIdFromAuth(authentication);
        OrderDto order = bookingOrderService.getOrderById(id, userId);
        return ResponseEntity.ok(order);
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<OrderDto> appendItems(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody AppendOrderItemsRequest request
    ) {
        boolean staff = authentication.getAuthorities().stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_STAFF") || role.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(bookingOrderService.appendItems(id, getUserIdFromAuth(authentication), staff, request.items()));
    }
}
