package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PromotionType;
import babyshop.enums.DiscountType;
import babyshop.enums.PromotionScope;
import babyshop.enums.PromotionStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "promotions")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "promotion_type", nullable = false, length = 30)
    private PromotionType promotionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 30)
    private DiscountType discountType;

    @Column(
        name = "discount_value",
        nullable = false,
        precision = 14,
        scale = 2
    )
    private BigDecimal discountValue;

    @Column(
        name = "minimum_order_amount",
        nullable = false,
        precision = 14,
        scale = 2
    )
    private BigDecimal minimumOrderAmount = BigDecimal.ZERO;

    @Column(
        name = "maximum_discount_amount",
        precision = 14,
        scale = 2
    )
    private BigDecimal maximumDiscountAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PromotionScope scope =
        PromotionScope.ALL_PRODUCTS;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PromotionStatus status =
        PromotionStatus.DRAFT;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "total_usage_limit")
    private Integer totalUsageLimit;

    @Column(name = "per_customer_usage_limit")
    private Integer perCustomerUsageLimit;

    @Column(name = "first_order_only", nullable = false)
    private boolean firstOrderOnly = false;

    @Column(nullable = false)
    private int priority = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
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

    public boolean isActive() {

        return status == PromotionStatus.ACTIVE;
    }

    public boolean isCoupon() {

        return promotionType == PromotionType.COUPON;
    }

    public boolean isAutomatic() {

        return promotionType == PromotionType.AUTOMATIC;
    }

    public boolean isExpired(Instant now) {

        return endsAt != null
            && !now.isBefore(endsAt);
    }

    public boolean isAvailable(Instant now) {

        return isActive()
            && startsAt != null
            && !now.isBefore(startsAt)
            && !isExpired(now);
    }

    public boolean isArchived() {

        return status == PromotionStatus.ARCHIVED;
    }
}