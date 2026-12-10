package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentAttemptStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentProviderType provider;

    @Column(
        name = "payment_number",
        nullable = false,
        unique = true,
        length = 100
    )
    private String paymentNumber;

    @Column(
        name = "idempotency_key",
        nullable = false,
        length = 100
    )
    private String idempotencyKey;

    @Column(name = "provider_payment_id", length = 255)
    private String providerPaymentId;

    @Column(name = "provider_session_id", length = 255)
    private String providerSessionId;
    
    @Column(name = "checkout_url", length = 2048)
    private String checkoutUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentAttemptStatus status =
            PaymentAttemptStatus.PENDING;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(
        name = "refunded_amount",
        nullable = false,
        precision = 14,
        scale = 2
    )
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(name = "failure_code", length = 100)
    private String failureCode;

    @Column(name = "failure_message", length = 500)
    private String failureMessage;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "paid_at")
    private Instant paidAt;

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

    public boolean isExpired() {

        return expiresAt != null

                && !Instant.now().isBefore(expiresAt);
    }

    public boolean isActiveAttempt() {

        return status == PaymentAttemptStatus.PENDING

                || status == PaymentAttemptStatus.PROCESSING

                || status == PaymentAttemptStatus.REQUIRES_REVIEW;
    }

    public boolean isSucceeded() {

        return status == PaymentAttemptStatus.SUCCEEDED;
    }

    public boolean isFullyRefunded() {

        return status == PaymentAttemptStatus.REFUNDED;
    }

    public BigDecimal getRemainingRefundableAmount() {

        return amount.subtract(refundedAmount);
    }

    public boolean isRefundable() {

        boolean refundableStatus =

                status == PaymentAttemptStatus.SUCCEEDED

                || status == PaymentAttemptStatus.PARTIALLY_REFUNDED

                || status == PaymentAttemptStatus.REFUND_PENDING

                || status == PaymentAttemptStatus.REQUIRES_REVIEW;

        return refundableStatus

                && paidAt != null

                && providerPaymentId != null

                && !providerPaymentId.isBlank()

                && getRemainingRefundableAmount().signum() > 0;
    }
}