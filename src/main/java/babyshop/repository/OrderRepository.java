package babyshop.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import babyshop.entity.Order;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;

import java.math.BigDecimal;

@Repository
public interface OrderRepository

        extends JpaRepository<Order, Long>,
                JpaSpecificationExecutor<Order> {

    // ==========================================
    // ORDER NUMBER
    // ==========================================

    Optional<Order> findByOrderNumber(
            String orderNumber
    );

    boolean existsByOrderNumber(
            String orderNumber
    );

    // ==========================================
    // CUSTOMER OWNERSHIP
    // ==========================================

    Optional<Order> findByIdAndUserId(

            Long id,

            Long userId
    );

    Optional<Order> findByOrderNumberAndUserId(

            String orderNumber,

            Long userId
    );

    // ==========================================
    // IDEMPOTENCY
    // ==========================================

    Optional<Order> findByUserIdAndIdempotencyKey(

            Long userId,

            String idempotencyKey
    );

    // ==========================================
    // CUSTOMER ORDER LIST
    // ==========================================

    Page<Order> findByUserId(

            Long userId,

            Pageable pageable
    );

    Page<Order> findByUserIdAndStatus(

            Long userId,

            OrderStatus status,

            Pageable pageable
    );

    // ==========================================
    // ADMIN FILTERS
    // ==========================================

    Page<Order> findByStatus(

            OrderStatus status,

            Pageable pageable
    );

    Page<Order> findByPaymentStatus(

            PaymentStatus paymentStatus,

            Pageable pageable
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :orderId
        """)
    Optional<Order> findByIdForUpdate(

            @Param("orderId")
            Long orderId
    );

    // ==========================================
    // CUSTOMER ORDER LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM Order o
        WHERE o.id = :orderId
        AND o.user.id = :userId
        """)
    Optional<Order> findByIdAndUserIdForUpdate(

            @Param("orderId")
            Long orderId,

            @Param("userId")
            Long userId
    );

    // ==========================================
    // EXPIRED PAYMENT ORDERS
    // ==========================================

    @Query("""
        SELECT o.id
        FROM Order o
        WHERE o.status = :status
        AND o.paymentExpiresAt <= :now
        ORDER BY o.paymentExpiresAt ASC, o.id ASC
        """)
    List<Long> findExpiredOrderIds(

            @Param("status")
            OrderStatus status,

            @Param("now")
            Instant now,

            Pageable pageable
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByUserId(
            Long userId
    );

    long countByStatus(
            OrderStatus status
    );

    long countByPaymentStatus(
            PaymentStatus paymentStatus
    );
    
 // ==========================================
 // DATE RANGE STATISTICS
 // ==========================================

 long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(

         Instant start,

         Instant end
 );

 // ==========================================
 // GROUPED ORDER STATUS STATISTICS
 // ==========================================

 @Query("""
     SELECT o.status, COUNT(o)
     FROM Order o
     GROUP BY o.status
     """)
 List<Object[]> countGroupedByStatus();

 // ==========================================
 // TOTAL PAID AMOUNT
 // ==========================================

 @Query("""
     SELECT COALESCE(SUM(o.totalPrice), 0)
     FROM Order o
     WHERE o.paymentStatus = :paymentStatus
     """)
 BigDecimal sumTotalByPaymentStatus(

         @Param("paymentStatus")
         PaymentStatus paymentStatus
 );

 // ==========================================
 // PAID AMOUNT BY DATE
 // ==========================================

 @Query("""
     SELECT COALESCE(SUM(o.totalPrice), 0)
     FROM Order o
     WHERE o.paymentStatus = :paymentStatus
     AND o.paidAt >= :start
     AND o.paidAt < :end
     """)
 BigDecimal sumPaidAmountBetween(

         @Param("paymentStatus")
         PaymentStatus paymentStatus,

         @Param("start")
         Instant start,

         @Param("end")
         Instant end
 );
 boolean existsByUserIdAndStatusNotIn(
		    Long userId,
		    java.util.Collection<OrderStatus> statuses
		);
}