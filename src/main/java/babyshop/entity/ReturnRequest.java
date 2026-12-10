package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnReason;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import jakarta.persistence.OneToOne;

@Entity
@Table(name = "return_requests")
@Getter
@Setter
@NoArgsConstructor
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, unique = true, length = 100)
    private String returnNumber;

    @Column(nullable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, length = 64)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnType returnType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnStatus status = ReturnStatus.REQUESTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ReturnReason reason;

    @Column(length = 1000)
    private String customerNote;

    @Column(length = 1000)
    private String adminNote;

    @Column(length = 500)
    private String rejectionReason;

    @Column(length = 500)
    private String cancellationReason;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal requestedRefundAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal approvedRefundAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    private Instant reviewedAt;

    private Instant approvedAt;

    private Instant rejectedAt;

    private Instant receivedAt;

    private Instant completedAt;

    private Instant cancelledAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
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

    public boolean isRefundRequest() {

        return returnType == ReturnType.REFUND;
    }

    public boolean isExchangeRequest() {

        return returnType == ReturnType.EXCHANGE;
    }

    public boolean isTerminal() {

        return status == ReturnStatus.COMPLETED
                || status == ReturnStatus.REJECTED
                || status == ReturnStatus.CANCELLED;
    }

    public boolean isCancellable() {

        return status == ReturnStatus.REQUESTED
                || status == ReturnStatus.APPROVED
                || status == ReturnStatus.AWAITING_SHIPMENT;
    }

    public boolean isReviewable() {

        return status == ReturnStatus.REQUESTED;
    }

    public BigDecimal getRemainingRefundAmount() {

        return approvedRefundAmount
                .subtract(refundedAmount)
                .max(BigDecimal.ZERO);
    }

    public boolean isFullyRefunded() {

        return approvedRefundAmount.signum() > 0
                && refundedAmount.compareTo(
                        approvedRefundAmount) >= 0;
    }
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_payment_id")
    private Payment refundPayment;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "payment_refund_id",
            unique = true
    )
    private PaymentRefund paymentRefund;

    @Column(
            name = "refund_idempotency_key",
            length = 100,
            unique = true
    )
    private String refundIdempotencyKey;
    
    public boolean hasRefundPayment() {

        return refundPayment != null;
    }

    public boolean hasPaymentRefund() {

        return paymentRefund != null;
    }

    public boolean hasRefundIdempotencyKey() {

        return refundIdempotencyKey != null
                && !refundIdempotencyKey.isBlank();
    }
}