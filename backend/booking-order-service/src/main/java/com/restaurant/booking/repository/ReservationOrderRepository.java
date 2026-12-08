package com.restaurant.booking.repository;

import com.restaurant.booking.entity.OrderStatus;
import com.restaurant.booking.entity.PaymentStatus;
import com.restaurant.booking.entity.ReservationOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository truy vấn dữ liệu Đơn đặt bàn và Hóa đơn gọi món.
 */
@Repository
public interface ReservationOrderRepository extends JpaRepository<ReservationOrder, Long> {

    Optional<ReservationOrder> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReservationOrder r WHERE r.id = :id")
    Optional<ReservationOrder> findForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReservationOrder> findByVnpTxnRef(String vnpTxnRef);

    List<ReservationOrder> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ReservationOrder> findByTableIdAndStatusIn(Long tableId, List<OrderStatus> statuses);

    boolean existsByTableIdAndStatusInAndIdNot(Long tableId, List<OrderStatus> statuses, Long id);

    boolean existsByTableIdAndCheckedInAtIsNotNullAndStatusInAndIdNot(Long tableId, List<OrderStatus> statuses, Long id);

    boolean existsByTableIdAndStatusInAndReservationTimeAfter(Long tableId, List<OrderStatus> statuses, Instant cutoff);

    @Query("""
            SELECT DISTINCT r.tableId FROM ReservationOrder r
            WHERE r.status NOT IN ('CANCELLED', 'COMPLETED')
            AND r.reservationTime BETWEEN :startTime AND :endTime
            """)
    List<Long> findConflictingTableIds(@Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    /**
     * Kiểm tra chống trùng lịch đặt bàn trên cùng 1 bàn trong khoảng thời gian (+/- 2 giờ).
     */
    @Query("SELECT COUNT(r) > 0 FROM ReservationOrder r " +
           "WHERE r.tableId = :tableId " +
           "AND r.status NOT IN ('CANCELLED', 'COMPLETED') " +
           "AND r.reservationTime BETWEEN :startTime AND :endTime")
    boolean existsConflictingReservation(
            @Param("tableId") Long tableId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    List<ReservationOrder> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    List<ReservationOrder> findByPaymentStatusOrderByCreatedAtDesc(PaymentStatus paymentStatus);

    @Query("""
            SELECT r FROM ReservationOrder r
            WHERE (:start IS NULL OR COALESCE(r.paidAt,
                CASE WHEN r.paymentStatus = 'PAID' THEN r.updatedAt ELSE NULL END, r.createdAt) >= :start)
              AND (:end IS NULL OR COALESCE(r.paidAt,
                CASE WHEN r.paymentStatus = 'PAID' THEN r.updatedAt ELSE NULL END, r.createdAt) < :end)
            """)
    List<ReservationOrder> findForRevenuePeriod(@Param("start") Instant start, @Param("end") Instant end);
}
