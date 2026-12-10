package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "custom_gift_box_settings")
@Getter
@Setter
@NoArgsConstructor
public class CustomGiftBoxSettings {

    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private boolean enabled = false;

    @Column(
        name = "min_items",
        nullable = false
    )
    private int minItems = 3;

    @Column(
        name = "max_items",
        nullable = false
    )
    private int maxItems = 20;

    @Column(
        name = "packaging_fee",
        nullable = false,
        precision = 12,
        scale = 2
    )
    private BigDecimal packagingFee =
            BigDecimal.ZERO;

    @Column(
        name = "preparation_days",
        nullable = false
    )
    private int preparationDays = 0;

    @Column(
        name = "allow_discounted_products",
        nullable = false
    )
    private boolean allowDiscountedProducts = false;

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