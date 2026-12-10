package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnShipmentStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "return_shipments")
@Getter
@Setter
@NoArgsConstructor
public class ReturnShipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "return_request_id",
            nullable = false,
            unique = true
    )
    private ReturnRequest returnRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "carrier_id")
    private ShippingCarrier carrier;

    @Column(length = 100)
    private String carrierName;

    @Column(length = 50)
    private String carrierCode;

    @Column(length = 150)
    private String trackingNumber;

    @Column(length = 2048)
    private String trackingUrl;

    @Column(length = 150)
    private String returnShippingCode;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnShipmentStatus status =
            ReturnShipmentStatus.PENDING;

    private Instant shippedAt;

    private Instant deliveredAt;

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

    public boolean hasTrackingNumber() {

        return trackingNumber != null
                && !trackingNumber.isBlank();
    }

    public boolean hasReturnShippingCode() {

        return returnShippingCode != null
                && !returnShippingCode.isBlank();
    }

    public boolean hasBeenShipped() {

        return shippedAt != null;
    }

    public boolean isDelivered() {

        return status == ReturnShipmentStatus.DELIVERED;
    }

    public boolean isTerminal() {

        return status == ReturnShipmentStatus.DELIVERED
                || status == ReturnShipmentStatus.CANCELLED;
    }

    public boolean isCancellable() {

        return status == ReturnShipmentStatus.PENDING
                && !hasBeenShipped();
    }

    public boolean isFreeShipping() {

        return shippingFee != null
                && shippingFee.signum() == 0;
    }
}