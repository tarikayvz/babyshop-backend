package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.StockMovementType;
import babyshop.enums.StockReferenceType;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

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
    // MOVEMENT TYPE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        name = "movement_type",
        nullable = false,
        length = 30
    )
    private StockMovementType movementType;

    // ==========================================
    // QUANTITIES
    // ==========================================

    @Column(
        name = "quantity_change",
        nullable = false
    )
    private int quantityChange;

    @Column(
        name = "previous_quantity",
        nullable = false
    )
    private int previousQuantity;

    @Column(
        name = "new_quantity",
        nullable = false
    )
    private int newQuantity;

    // ==========================================
    // REASON
    // ==========================================

    @Column(length = 500)
    private String reason;

    // ==========================================
    // REFERENCE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        name = "reference_type",
        length = 30
    )
    private StockReferenceType referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    // ==========================================
    // PERFORMED BY
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by")
    private User performedBy;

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