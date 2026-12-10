package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "gift_box_items")
@Getter
@Setter
@NoArgsConstructor
public class GiftBoxItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // GIFT BOX
    // ==========================================

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "gift_box_id",
        nullable = false
    )
    private GiftBox giftBox;

    // ==========================================
    // PRODUCT
    // ==========================================

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "product_id",
        nullable = false
    )
    private Product product;

    // ==========================================
    // VARIANT
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    // ==========================================
    // QUANTITY
    // ==========================================

    @Column(nullable = false)
    private int quantity = 1;

    @Column(
        name = "sort_order",
        nullable = false
    )
    private int sortOrder = 0;

    // ==========================================
    // CREATED AT
    // ==========================================

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @PrePersist
    public void prePersist() {

        createdAt = Instant.now();
    }
}