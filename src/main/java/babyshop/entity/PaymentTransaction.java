package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PaymentTransactionType;
import babyshop.enums.PaymentTransactionStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@NoArgsConstructor
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "transaction_type",
        nullable = false,
        length = 30
    )
    private PaymentTransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentTransactionStatus status =
            PaymentTransactionStatus.PENDING;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(name = "provider_transaction_id", length = 255)
    private String providerTransactionId;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(length = 500)
    private String description;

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

        return status == PaymentTransactionStatus.SUCCEEDED;
    }

    public boolean isUnknown() {

        return status == PaymentTransactionStatus.UNKNOWN;
    }
}