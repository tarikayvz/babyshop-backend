package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.CartItemType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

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
    // ORDER RELATIONSHIP
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // ==========================================
    // ITEM TYPE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type",
            nullable = false,
            length = 30)
    private CartItemType itemType;

    // ==========================================
    // PRODUCT REFERENCES
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gift_box_id")
    private GiftBox giftBox;

    // ==========================================
    // PRODUCT SNAPSHOT
    // ==========================================

    @Column(nullable = false, length = 250)
    private String name;

    @Column(length = 250)
    private String slug;

    @Column(length = 100)
    private String sku;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "selected_options",
            columnDefinition = "TEXT")
    private String selectedOptions;

    // ==========================================
    // QUANTITY
    // ==========================================

    @Column(nullable = false)
    private int quantity;

    // ==========================================
    // PRICE SNAPSHOT
    // ==========================================

    @Column(name = "original_unit_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal originalUnitPrice;

    @Column(name = "unit_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "discount_amount",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "packaging_fee",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal packagingFee = BigDecimal.ZERO;

    @Column(name = "total_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal totalPrice;

    // ==========================================
    // PREPARATION
    // ==========================================

    @Column(name = "preparation_days", nullable = false)
    private int preparationDays;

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

    // ==========================================
    // HELPER METHODS
    // ==========================================

    public boolean isProduct() {

        return itemType == CartItemType.PRODUCT;
    }

    public boolean isGiftBox() {

        return itemType == CartItemType.GIFT_BOX;
    }

    public boolean isCustomGiftBox() {

        return itemType == CartItemType.CUSTOM_GIFT_BOX;
    }

    public boolean hasComponents() {

        return isGiftBox() || isCustomGiftBox();
    }
    @Column(
    	    name = "promotion_discount_amount",
    	    nullable = false,
    	    precision = 14,
    	    scale = 2
    	)
    	private BigDecimal promotionDiscountAmount =
    	    new BigDecimal("0.00");
}