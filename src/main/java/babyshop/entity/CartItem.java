package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.CartItemType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cart_items")
@Getter
@Setter
@NoArgsConstructor
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "cart_id",
        nullable = false
    )
    private Cart cart;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "item_type",
        nullable = false,
        length = 30
    )
    private CartItemType itemType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gift_box_id")
    private GiftBox giftBox;

    @Column(nullable = false)
    private int quantity = 1;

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
}