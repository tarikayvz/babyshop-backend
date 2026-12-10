package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.*;

import babyshop.enums.ShipmentStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipments")
@Getter
@Setter
@NoArgsConstructor
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // RELATIONSHIPS
    // ==========================================

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_id",
        nullable = false,
        unique = true
    )
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "shipping_method_id",
        nullable = false
    )
    private ShippingMethod shippingMethod;

    // ==========================================
    // SHIPMENT INFORMATION
    // ==========================================

    @Column(
        name = "shipment_number",
        nullable = false,
        unique = true,
        length = 100
    )
    private String shipmentNumber;

    // ==========================================
    // CARRIER SNAPSHOT
    // ==========================================

    @Column(
        name = "carrier_name",
        nullable = false,
        length = 100
    )
    private String carrierName;

    @Column(
        name = "carrier_code",
        nullable = false,
        length = 50
    )
    private String carrierCode;

    @Column(
        name = "shipping_method_name",
        nullable = false,
        length = 100
    )
    private String shippingMethodName;

    @Column(
        name = "shipping_method_code",
        nullable = false,
        length = 50
    )
    private String shippingMethodCode;

    // ==========================================
    // PRICE SNAPSHOT
    // ==========================================

    @Column(
        name = "shipping_fee",
        nullable = false,
        precision = 12,
        scale = 2
    )
    private BigDecimal shippingFee;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(name = "free_shipping", nullable = false)
    private boolean freeShipping = false;

    // ==========================================
    // DELIVERY ESTIMATION
    // ==========================================

    @Column(name = "min_delivery_days", nullable = false)
    private int minDeliveryDays;

    @Column(name = "max_delivery_days", nullable = false)
    private int maxDeliveryDays;

    @Column(name = "estimated_delivery_date")
    private LocalDate estimatedDeliveryDate;

    // ==========================================
    // STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentStatus status =
            ShipmentStatus.PENDING;

    // ==========================================
    // TRACKING
    // ==========================================

    @Column(name = "tracking_number", length = 150)
    private String trackingNumber;

    @Column(name = "tracking_url", length = 2048)
    private String trackingUrl;

    // ==========================================
    // STATUS TIMESTAMPS
    // ==========================================

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    // ==========================================
    // AUDIT
    // ==========================================

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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

    public boolean hasBeenShipped() {

        return shippedAt != null;
    }

    public boolean isDelivered() {

        return status == ShipmentStatus.DELIVERED;
    }

    public boolean isTerminal() {

        return status == ShipmentStatus.DELIVERED

                || status == ShipmentStatus.RETURNED

                || status == ShipmentStatus.CANCELLED;
    }

    public boolean isCancellable() {

        return !hasBeenShipped()

                && (
                    status == ShipmentStatus.PENDING

                    || status == ShipmentStatus.PREPARING

                    || status == ShipmentStatus.READY_TO_SHIP
                );
    }
}