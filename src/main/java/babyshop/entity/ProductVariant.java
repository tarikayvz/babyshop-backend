package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "product_variants")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cost_price", precision = 14, scale = 2)
    private BigDecimal costPrice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false,
            unique = true,
            length = 100)
    private String sku;

    @Column(name = "combination_key",
            nullable = false,
            length = 500)
    private String combinationKey;

    @Column(nullable = false,
            precision = 12,
            scale = 2)
    private BigDecimal price;

    @Column(name = "sale_price",
            precision = 12,
            scale = 2)
    private BigDecimal salePrice;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity = 0;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "variant_option_values",

        joinColumns = @JoinColumn(
            name = "variant_id"
        ),

        inverseJoinColumns = @JoinColumn(
            name = "option_value_id"
        )
    )
    private Set<ProductOptionValue> optionValues =
            new HashSet<>();

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE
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

    // ==========================================
    // EFFECTIVE PRICE
    // ==========================================

    public BigDecimal getEffectivePrice() {

        return salePrice != null
                ? salePrice
                : price;
    }

    public boolean isInStock() {

        return active && stockQuantity > 0;
    }
}