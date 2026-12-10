package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_item_components")
@Getter
@Setter
@NoArgsConstructor
public class OrderItemComponent {

    // ==========================================
    // ID
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unit_cost", precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "total_cost", precision = 14, scale = 2)
    private BigDecimal totalCost;

    // ==========================================
    // ORDER ITEM RELATIONSHIP
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    // ==========================================
    // PRODUCT REFERENCES
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    // ==========================================
    // PRODUCT SNAPSHOT
    // ==========================================

    @Column(name = "product_name",
            nullable = false,
            length = 200)
    private String productName;

    @Column(name = "product_slug", length = 250)
    private String productSlug;

    @Column(nullable = false, length = 100)
    private String sku;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "selected_options",
            columnDefinition = "TEXT")
    private String selectedOptions;

    // ==========================================
    // QUANTITY INFORMATION
    // ==========================================

    @Column(name = "quantity_per_box", nullable = false)
    private int quantityPerBox;

    @Column(name = "total_quantity", nullable = false)
    private int totalQuantity;

    // ==========================================
    // PRICE SNAPSHOT
    // ==========================================

    @Column(name = "unit_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "total_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal totalPrice;

    // ==========================================
    // TIMESTAMP
    // ==========================================

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        this.createdAt = Instant.now();
    }
}