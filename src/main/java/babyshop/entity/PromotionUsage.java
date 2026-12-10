package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.PromotionUsageStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "promotion_usages")
@Getter
@Setter
@NoArgsConstructor
public class PromotionUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "promotion_id", nullable = false)
    private Promotion promotion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "order_id",
        nullable = false,
        unique = true
    )
    private Order order;

    @Column(name = "promotion_name", nullable = false, length = 150)
    private String promotionName;

    @Column(name = "promotion_code", length = 50)
    private String promotionCode;

    @Column(
        name = "discount_amount",
        nullable = false,
        precision = 14,
        scale = 2
    )
    private BigDecimal discountAmount;

    @Column(
        name = "eligible_amount",
        nullable = false,
        precision = 14,
        scale = 2
    )
    private BigDecimal eligibleAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PromotionUsageStatus status =
        PromotionUsageStatus.RESERVED;

    @Column(name = "reserved_at", nullable = false)
    private Instant reservedAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "release_reason", length = 500)
    private String releaseReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        if (reservedAt == null) {
            reservedAt = now;
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public boolean isReserved() {
        return status == PromotionUsageStatus.RESERVED;
    }

    public boolean isConsumed() {
        return status == PromotionUsageStatus.CONSUMED;
    }

    public boolean isReleased() {
        return status == PromotionUsageStatus.RELEASED;
    }
}