package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PaymentRefundStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_refunds")
@Getter
@Setter
@NoArgsConstructor
public class PaymentRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by")
    private User requestedBy;

    @Column(
        name = "refund_number",
        nullable = false,
        unique = true,
        length = 100
    )
    private String refundNumber;

    @Column(
        name = "idempotency_key",
        nullable = false,
        length = 100
    )
    private String idempotencyKey;

    @Column(name = "provider_refund_id", length = 255)
    private String providerRefundId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentRefundStatus status =
            PaymentRefundStatus.PENDING;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "failure_code", length = 100)
    private String failureCode;

    @Column(name = "failure_message", length = 500)
    private String failureMessage;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = Instant.now();
    }

    // ==========================================
    // BUSINESS HELPERS
    // ==========================================

    public boolean isSucceeded() {

        return status == PaymentRefundStatus.SUCCEEDED;
    }

    public boolean isPending() {

        return status == PaymentRefundStatus.PENDING

                || status == PaymentRefundStatus.PROCESSING

                || status == PaymentRefundStatus.REQUIRES_REVIEW;
    }
}