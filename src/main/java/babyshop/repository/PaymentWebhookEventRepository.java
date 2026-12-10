package babyshop.repository;

import java.time.Instant;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import babyshop.entity.PaymentWebhookEvent;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentWebhookStatus;

@Repository
public interface PaymentWebhookEventRepository

        extends JpaRepository<PaymentWebhookEvent, Long> {

    // ==========================================
    // WEBHOOK IDEMPOTENCY
    // ==========================================

    Optional<PaymentWebhookEvent>
            findByProviderAndProviderEventId(

                PaymentProviderType provider,

                String providerEventId
            );

    boolean existsByProviderAndProviderEventId(

            PaymentProviderType provider,

            String providerEventId
    );

    // ==========================================
    // PAYMENT WEBHOOKS
    // ==========================================

    List<PaymentWebhookEvent>
            findByPaymentIdOrderByReceivedAtDescIdDesc(

                Long paymentId
            );

    Page<PaymentWebhookEvent> findByPaymentId(

            Long paymentId,

            Pageable pageable
    );

    // ==========================================
    // STATUS FILTER
    // ==========================================

    Page<PaymentWebhookEvent> findByStatus(

            PaymentWebhookStatus status,

            Pageable pageable
    );

    Page<PaymentWebhookEvent> findByProvider(

            PaymentProviderType provider,

            Pageable pageable
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e
        FROM PaymentWebhookEvent e
        WHERE e.id = :eventId
        """)
    Optional<PaymentWebhookEvent> findByIdForUpdate(

            @Param("eventId")
            Long eventId
    );

    // ==========================================
    // RECONCILIATION CANDIDATES
    // ==========================================

    @Query("""
        SELECT e.id
        FROM PaymentWebhookEvent e
        WHERE e.status IN :statuses
        AND e.signatureVerified = true
        AND e.attemptCount < :maxAttempts
        AND e.updatedAt <= :threshold
        ORDER BY e.updatedAt ASC, e.id ASC
        """)
    List<Long> findReconciliationEventIds(

            @Param("statuses")
            Collection<PaymentWebhookStatus> statuses,

            @Param("maxAttempts")
            int maxAttempts,

            @Param("threshold")
            Instant threshold,

            Pageable pageable
    );

    // ==========================================
    // STATISTICS
    // ==========================================

    long countByStatus(
            PaymentWebhookStatus status
    );

    long countByPaymentId(
            Long paymentId
    );
}