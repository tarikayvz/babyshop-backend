package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentWebhookStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_webhook_events")
@Getter
@Setter
@NoArgsConstructor
public class PaymentWebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentProviderType provider;

    @Column(
        name = "provider_event_id",
        nullable = false,
        length = 255
    )
    private String providerEventId;

    @Column(
        name = "event_type",
        nullable = false,
        length = 100
    )
    private String eventType;

    @Column(
        name = "payload_hash",
        nullable = false,
        length = 64
    )
    private String payloadHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentWebhookStatus status =
            PaymentWebhookStatus.RECEIVED;

    @Column(name = "signature_verified", nullable = false)
    private boolean signatureVerified = false;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(
        name = "received_at",
        nullable = false,
        updatable = false
    )
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        receivedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = Instant.now();
    }

    // ==========================================
    // BUSINESS HELPERS
    // ==========================================

    public boolean isProcessed() {

        return status == PaymentWebhookStatus.PROCESSED;
    }

    public boolean isTerminal() {

        return status == PaymentWebhookStatus.PROCESSED

                || status == PaymentWebhookStatus.IGNORED;
    }
}