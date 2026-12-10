package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "custom_gift_box_discount_tiers")
@Getter
@Setter
@NoArgsConstructor
public class CustomGiftBoxDiscountTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "settings_id",
        nullable = false
    )
    private CustomGiftBoxSettings settings;

    @Column(
        nullable = false,
        length = 100
    )
    private String name;

    @Column(
        name = "min_quantity",
        nullable = false
    )
    private int minQuantity;

    @Column(
        name = "discount_percentage",
        nullable = false,
        precision = 5,
        scale = 2
    )
    private BigDecimal discountPercentage;

    @Column(nullable = false)
    private boolean active = true;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(
        name = "updated_at",
        nullable = false
    )
    private Instant updatedAt;

    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    public void prePersist() {

        Instant now = Instant.now();

        createdAt = now;

        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {

        updatedAt = Instant.now();
    }
}