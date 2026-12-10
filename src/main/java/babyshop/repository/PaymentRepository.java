package babyshop.repository;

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

import babyshop.entity.Payment;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentAttemptStatus;

@Repository
public interface PaymentRepository

        extends JpaRepository<Payment, Long>,
                JpaSpecificationExecutor<Payment> {

    // ==========================================
    // PAYMENT NUMBER
    // ==========================================

    Optional<Payment> findByPaymentNumber(
            String paymentNumber
    );

    boolean existsByPaymentNumber(
            String paymentNumber
    );

    // ==========================================
    // ORDER PAYMENTS
    // ==========================================

    List<Payment> findByOrderIdOrderByCreatedAtDescIdDesc(
            Long orderId
    );

    Optional<Payment> findByIdAndOrderId(
            Long id,
            Long orderId
    );

    Optional<Payment> findFirstByOrderIdAndStatusInOrderByCreatedAtDescIdDesc(

            Long orderId,

            Collection<PaymentAttemptStatus> statuses
    );

    boolean existsByOrderIdAndStatusIn(

            Long orderId,

            Collection<PaymentAttemptStatus> statuses
    );

    long countByOrderId(Long orderId);

    // ==========================================
    // IDEMPOTENCY
    // ==========================================

    Optional<Payment> findByOrderIdAndIdempotencyKey(

            Long orderId,

            String idempotencyKey
    );

    // ==========================================
    // PROVIDER REFERENCES
    // ==========================================

    Optional<Payment> findByProviderAndProviderPaymentId(

            PaymentProviderType provider,

            String providerPaymentId
    );

    Optional<Payment> findByProviderAndProviderSessionId(

            PaymentProviderType provider,

            String providerSessionId
    );

    // ==========================================
    // CUSTOMER OWNERSHIP
    // ==========================================

    Optional<Payment> findByIdAndOrder_User_Id(

            Long id,

            Long userId
    );

    Page<Payment> findByOrder_User_Id(

            Long userId,

            Pageable pageable
    );

    // ==========================================
    // ADMIN FILTERS
    // ==========================================

    Page<Payment> findByStatus(

            PaymentAttemptStatus status,

            Pageable pageable
    );

    Page<Payment> findByProvider(

            PaymentProviderType provider,

            Pageable pageable
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Payment p
        WHERE p.id = :paymentId
        """)
    Optional<Payment> findByIdForUpdate(

            @Param("paymentId")
            Long paymentId
    );

    // ==========================================
    // EXPIRED PAYMENT ATTEMPTS
    // ==========================================

    @Query("""
        SELECT p.id
        FROM Payment p
        WHERE p.status IN :statuses
        AND p.expiresAt <= :now
        ORDER BY p.expiresAt ASC, p.id ASC
        """)
    List<Long> findExpiredPaymentIds(

            @Param("statuses")
            Collection<PaymentAttemptStatus> statuses,

            @Param("now")
            Instant now,

            Pageable pageable
    );

    // ==========================================
    // RECONCILIATION
    // ==========================================

    @Query("""
        SELECT p.id
        FROM Payment p
        WHERE p.status IN :statuses
        AND p.updatedAt <= :threshold
        ORDER BY p.updatedAt ASC, p.id ASC
        """)
    List<Long> findReconciliationPaymentIds(

            @Param("statuses")
            Collection<PaymentAttemptStatus> statuses,

            @Param("threshold")
            Instant threshold,

            Pageable pageable
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByStatus(
            PaymentAttemptStatus status
    );

    long countByProvider(
            PaymentProviderType provider
    );
}