package babyshop.repository;

import java.math.BigDecimal;
import java.time.Instant;

import java.util.Collection;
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

import babyshop.entity.PaymentRefund;

import babyshop.enums.PaymentRefundStatus;

@Repository
public interface PaymentRefundRepository

        extends JpaRepository<PaymentRefund, Long>,
                JpaSpecificationExecutor<PaymentRefund> {

    // ==========================================
    // REFUND NUMBER
    // ==========================================

    Optional<PaymentRefund> findByRefundNumber(
            String refundNumber
    );

    boolean existsByRefundNumber(
            String refundNumber
    );

    // ==========================================
    // PAYMENT REFUNDS
    // ==========================================

    List<PaymentRefund>
            findByPaymentIdOrderByCreatedAtDescIdDesc(

                Long paymentId
            );

    Page<PaymentRefund> findByPaymentId(

            Long paymentId,

            Pageable pageable
    );

    Optional<PaymentRefund> findByIdAndPaymentId(

            Long id,

            Long paymentId
    );

    // ==========================================
    // IDEMPOTENCY
    // ==========================================

    Optional<PaymentRefund> findByPaymentIdAndIdempotencyKey(

            Long paymentId,

            String idempotencyKey
    );

    // ==========================================
    // PROVIDER REFUND
    // ==========================================

    Optional<PaymentRefund> findByPaymentIdAndProviderRefundId(

            Long paymentId,

            String providerRefundId
    );

    // ==========================================
    // CUSTOMER OWNERSHIP
    // ==========================================

    Optional<PaymentRefund> findByIdAndPayment_Order_User_Id(

            Long id,

            Long userId
    );

    // ==========================================
    // ADMIN FILTERS
    // ==========================================

    Page<PaymentRefund> findByStatus(

            PaymentRefundStatus status,

            Pageable pageable
    );

    Page<PaymentRefund> findByRequestedById(

            Long requestedById,

            Pageable pageable
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM PaymentRefund r
        WHERE r.id = :refundId
        """)
    Optional<PaymentRefund> findByIdForUpdate(

            @Param("refundId")
            Long refundId
    );

    // ==========================================
    // REFUND AMOUNT CALCULATION
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(r.amount), 0)
        FROM PaymentRefund r
        WHERE r.payment.id = :paymentId
        AND r.status IN :statuses
        """)
    BigDecimal sumAmountByPaymentIdAndStatuses(

            @Param("paymentId")
            Long paymentId,

            @Param("statuses")
            Collection<PaymentRefundStatus> statuses
    );

    // ==========================================
    // PENDING REFUND CONTROL
    // ==========================================

    boolean existsByPaymentIdAndStatusIn(

            Long paymentId,

            Collection<PaymentRefundStatus> statuses
    );

    // ==========================================
    // REFUND RECONCILIATION
    // ==========================================

    @Query("""
        SELECT r.id
        FROM PaymentRefund r
        WHERE r.status IN :statuses
        AND r.updatedAt <= :threshold
        ORDER BY r.updatedAt ASC, r.id ASC
        """)
    List<Long> findReconciliationRefundIds(

            @Param("statuses")
            Collection<PaymentRefundStatus> statuses,

            @Param("threshold")
            Instant threshold,

            Pageable pageable
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByPaymentId(
            Long paymentId
    );

    long countByStatus(
            PaymentRefundStatus status
    );
}