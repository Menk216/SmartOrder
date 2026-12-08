package com.restaurant.booking.repository;

import com.restaurant.booking.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Repository truy vấn Chi tiết món ăn trong hóa đơn.
 */
@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderId(Long orderId);

    @Query("""
            SELECT oi.menuItemName, SUM(oi.quantity), SUM(oi.subtotal)
            FROM OrderItem oi JOIN oi.order o
            WHERE o.status = 'COMPLETED' AND o.paymentStatus = 'PAID'
              AND (:start IS NULL OR COALESCE(o.paidAt, o.updatedAt, o.createdAt) >= :start)
              AND (:end IS NULL OR COALESCE(o.paidAt, o.updatedAt, o.createdAt) < :end)
            GROUP BY oi.menuItemName
            ORDER BY SUM(oi.quantity) DESC
            """)
    List<Object[]> findTopSellingItems(@org.springframework.data.repository.query.Param("start") Instant start,
                                       @org.springframework.data.repository.query.Param("end") Instant end);
}
