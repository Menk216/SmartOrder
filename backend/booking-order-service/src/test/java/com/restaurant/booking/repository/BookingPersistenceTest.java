package com.restaurant.booking.repository;

import com.restaurant.booking.entity.OrderStatus;
import com.restaurant.booking.entity.PaymentStatus;
import com.restaurant.booking.entity.ReservationOrder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:booking_persistence;MODE=MySQL",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BookingPersistenceTest {

    @Autowired
    private ReservationOrderRepository orders;

    @Autowired
    private TableReservationLockRepository locks;

    @Autowired
    private OrderItemRepository items;

    @Test
    void reusesDiningTableLockAndFindsReservationsInWindow() {
        Instant now = Instant.now();
        locks.acquire(3L);
        locks.acquire(3L);
        assertThat(locks.count()).isEqualTo(1);
        orders.saveAndFlush(order("BOOKED", now).build());

        assertThat(orders.findConflictingTableIds(now.minusSeconds(30), now.plusSeconds(30)))
                .containsExactly(3L);
    }

    @Test
    void attributesPaidOrdersToTheirSettlementDate() {
        Instant payment = Instant.parse("2026-12-01T17:30:00Z");
        var paid = orders.saveAndFlush(order("SETTLED", payment.minusSeconds(7200))
                .paidAt(payment)
                .paymentStatus(PaymentStatus.PAID)
                .status(OrderStatus.COMPLETED)
                .build());

        assertThat(orders.findForRevenuePeriod(payment, payment.plusSeconds(90)))
                .extracting(ReservationOrder::getId).containsExactly(paid.getId());
        assertThat(orders.findForRevenuePeriod(null, payment)).isEmpty();
        assertThat(items.findTopSellingItems(payment, payment.plusSeconds(90))).isEmpty();
    }

    private ReservationOrder.ReservationOrderBuilder order(String code, Instant reservation) {
        return ReservationOrder.builder()
                .orderCode(code)
                .userId(1L)
                .customerName("Khách kiểm thử")
                .customerEmail("qa@example.test")
                .customerPhone("0900000000")
                .tableId(3L)
                .tableNumber("T03")
                .partySize(2)
                .reservationTime(reservation);
    }
}
