package babyshop.entity;

import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.OrderStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_status_histories")
@Getter
@Setter
@NoArgsConstructor
public class OrderStatusHistory {

    // ==========================================
    // ID
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // ORDER RELATIONSHIP
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // ==========================================
    // STATUS INFORMATION
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private OrderStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status",
            nullable = false,
            length = 30)
    private OrderStatus newStatus;

    @Column(length = 500)
    private String reason;

    // ==========================================
    // CHANGED BY
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private User changedBy;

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