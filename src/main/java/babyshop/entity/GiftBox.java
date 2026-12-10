package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.GiftBoxStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "gift_boxes")
@Getter
@Setter
@NoArgsConstructor
public class GiftBox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // GENERAL INFORMATION
    // ==========================================

    @Column(nullable = false, length = 200)
    private String name;

    @Column(
        nullable = false,
        unique = true,
        length = 250
    )
    private String slug;

    @Column(
        nullable = false,
        unique = true,
        length = 100
    )
    private String sku;

    @Column(
        name = "short_description",
        length = 500
    )
    private String shortDescription;

    @Column(columnDefinition = "TEXT")
    private String description;

    // ==========================================
    // PRICE
    // ==========================================

    @Column(
        nullable = false,
        precision = 12,
        scale = 2
    )
    private BigDecimal price;

    @Column(
        name = "sale_price",
        precision = 12,
        scale = 2
    )
    private BigDecimal salePrice;

    // ==========================================
    // STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GiftBoxStatus status = GiftBoxStatus.DRAFT;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(
        name = "preparation_days",
        nullable = false
    )
    private int preparationDays = 0;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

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

    // ==========================================
    // EFFECTIVE PRICE
    // ==========================================

    public BigDecimal getEffectivePrice() {

        return salePrice != null

                ? salePrice

                : price;
    }
}