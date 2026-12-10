package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnItemCondition;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnReason;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "return_items")
@Getter
@Setter
@NoArgsConstructor
public class ReturnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "return_request_id", nullable = false)
    private ReturnRequest returnRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int approvedQuantity = 0;

    @Column(nullable = false)
    private int receivedQuantity = 0;

    @Column(nullable = false)
    private int restockedQuantity = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnItemStatus status =
            ReturnItemStatus.REQUESTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReturnItemCondition itemCondition =
            ReturnItemCondition.NOT_INSPECTED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ReturnReason reason;

    @Column(length = 1000)
    private String customerNote;

    @Column(length = 1000)
    private String inspectionNote;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitRefundAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal requestedRefundAmount =
            BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal approvedRefundAmount =
            BigDecimal.ZERO;

    private Instant inspectedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = Instant.now();
    }

    // ==========================================
    // BUSINESS HELPERS
    // ==========================================

    public boolean isInspected() {

        return inspectedAt != null
                && itemCondition
                    != ReturnItemCondition.NOT_INSPECTED;
    }

    public boolean isFullyReceived() {

        return approvedQuantity > 0
                && receivedQuantity == approvedQuantity;
    }

    public int getRemainingReceiveQuantity() {

        return Math.max(
                0,
                approvedQuantity - receivedQuantity
        );
    }

    public int getRemainingRestockQuantity() {

        return Math.max(
                0,
                receivedQuantity - restockedQuantity
        );
    }

    public boolean isRestockable() {

        boolean suitableCondition =
                itemCondition == ReturnItemCondition.UNOPENED
                || itemCondition == ReturnItemCondition.LIKE_NEW;

        return isInspected()
                && suitableCondition
                && (status == ReturnItemStatus.ACCEPTED
                    || status == ReturnItemStatus.COMPLETED)
                && getRemainingRestockQuantity() > 0;
    }

    public boolean isTerminal() {

        return status == ReturnItemStatus.COMPLETED
                || status == ReturnItemStatus.REJECTED
                || status == ReturnItemStatus.CANCELLED;
    }
}