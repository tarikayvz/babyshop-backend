package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipping_methods")
@Getter
@Setter
@NoArgsConstructor
public class ShippingMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "carrier_id", nullable = false)
    private ShippingCarrier carrier;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(
        name = "free_shipping_threshold",
        precision = 12,
        scale = 2
    )
    private BigDecimal freeShippingThreshold;

    @Column(name = "min_delivery_days", nullable = false)
    private int minDeliveryDays = 1;

    @Column(name = "max_delivery_days", nullable = false)
    private int maxDeliveryDays = 5;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "default_method", nullable = false)
    private boolean defaultMethod = false;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE CALLBACKS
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

    public boolean isAvailable() {

        return active

                && carrier != null

                && carrier.isActive();
    }

    public boolean hasFreeShippingThreshold() {

        return freeShippingThreshold != null

                && freeShippingThreshold.signum() > 0;
    }

    public boolean isAlwaysFree() {

        return price != null

                && price.signum() == 0;
    }
}