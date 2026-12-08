package com.restaurant.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restaurant.booking.dto.CreateOrderRequest;
import com.restaurant.booking.dto.OrderDto;
import com.restaurant.booking.entity.OrderStatus;
import com.restaurant.booking.entity.PaymentMethod;
import com.restaurant.booking.entity.PaymentStatus;
import com.restaurant.booking.exception.CatalogServiceUnavailableException;
import com.restaurant.booking.security.JwtAuthenticationFilter;
import com.restaurant.booking.service.BookingOrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookingCustomerControllerTest {

    private static final UsernamePasswordAuthenticationToken CUSTOMER = new UsernamePasswordAuthenticationToken(
            "customer1", 1L, AuthorityUtils.createAuthorityList("ROLE_CUSTOMER"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingOrderService bookingOrderService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @ParameterizedTest
    @ValueSource(longs = {-120, 3600})
    @DisplayName("API POST /api/v1/orders tạo đơn đặt bàn thành công")
    void testCreateOrder(long secondsFromNow) throws Exception {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .tableId(1L)
                .reservationTime(Instant.now().plusSeconds(secondsFromNow))
                .partySize(2)
                .customerName("Nguyễn Văn B")
                .customerEmail("vanb@gmail.com")
                .paymentMethod(PaymentMethod.VNPAY)
                .build();

        OrderDto mockDto = OrderDto.builder()
                .id(1L)
                .orderCode("BV2026101701")
                .tableNumber("Ban 01")
                .totalAmount(BigDecimal.valueOf(150000))
                .status(OrderStatus.PENDING)
                .paymentStatus(PaymentStatus.UNPAID)
                .build();

        when(bookingOrderService.createOrder(anyLong(), any(CreateOrderRequest.class))).thenReturn(mockDto);

        mockMvc.perform(post("/api/v1/orders").principal(CUSTOMER)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderCode").value("BV2026101701"))
                .andExpect(jsonPath("$.tableNumber").value("Ban 01"));
    }

    @Test
    @DisplayName("API trả về lỗi 400 khi thời gian đặt bàn sai định dạng")
    void testCreateOrderWithMalformedReservationTime() throws Exception {
        mockMvc.perform(post("/api/v1/orders").principal(CUSTOMER)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":1,"reservationTime":"29:65","partySize":2,"customerEmail":"customer@example.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu gửi lên không đúng định dạng."));
    }

    @Test
    @DisplayName("API GET /api/v1/orders/my trả về danh sách lịch sử đơn")
    void testGetMyOrders() throws Exception {
        OrderDto mockDto = OrderDto.builder()
                .id(1L)
                .orderCode("BV2026101701")
                .tableNumber("Ban 01")
                .build();

        when(bookingOrderService.getCustomerOrders(anyLong())).thenReturn(List.of(mockDto));

        mockMvc.perform(get("/api/v1/orders/my").principal(CUSTOMER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderCode").value("BV2026101701"));
    }

    @Test
    @DisplayName("API trả về 503 Service Unavailable khi Catalog Service bị ngắt mạch")
    void testCreateOrderReturns503WhenCatalogUnavailable() throws Exception {
        CreateOrderRequest request = CreateOrderRequest.builder()
                .tableId(1L)
                .reservationTime(Instant.now().plusSeconds(3600))
                .partySize(2)
                .customerName("Nguyễn Văn B")
                .customerEmail("vanb@gmail.com")
                .paymentMethod(PaymentMethod.VNPAY)
                .build();

        when(bookingOrderService.createOrder(anyLong(), any(CreateOrderRequest.class)))
                .thenThrow(new CatalogServiceUnavailableException(
                        "Dịch vụ quản lý bàn ăn (Catalog Service) hiện không khả dụng.",
                        new RuntimeException("CircuitBreaker OPEN")
                ));

        mockMvc.perform(post("/api/v1/orders").principal(CUSTOMER)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"));
    }
}
