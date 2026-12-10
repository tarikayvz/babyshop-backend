package babyshop.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    // ==========================================
    // ID
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ==========================================
    // ORDER IDENTIFICATION
    // ==========================================

    @Column(name = "order_number",
            nullable = false,
            unique = true,
            length = 50)
    private String orderNumber;

    @Column(name = "idempotency_key",
            nullable = false,
            length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash",
            nullable = false,
            length = 64)
    private String requestHash;

    // ==========================================
    // STATUS INFORMATION
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status =
            OrderStatus.PENDING_PAYMENT;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status",
            nullable = false,
            length = 30)
    private PaymentStatus paymentStatus =
            PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "stock_status",
            nullable = false,
            length = 30)
    private OrderStockStatus stockStatus =
            OrderStockStatus.NOT_RESERVED;

    // ==========================================
    // FINANCIAL INFORMATION
    // ==========================================

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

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

    @Column(name = "shipping_fee",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "total_price",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal totalPrice = BigDecimal.ZERO;

    // ==========================================
    // ORDER DETAILS
    // ==========================================

    @Column(name = "preparation_days", nullable = false)
    private int preparationDays;

    @Column(name = "customer_note", length = 1000)
    private String customerNote;

    @Column(name = "customer_email",
            nullable = false,
            length = 255)
    private String customerEmail;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    // ==========================================
    // PAYMENT AND CANCELLATION DATES
    // ==========================================

    @Column(name = "payment_expires_at", nullable = false)
    private Instant paymentExpiresAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    public boolean isPaid() {

        return paymentStatus == PaymentStatus.PAID;
    }

    public boolean isStockReserved() {

        return stockStatus == OrderStockStatus.RESERVED;
    }

    public boolean isPaymentExpired() {

        return status == OrderStatus.PENDING_PAYMENT

                && paymentExpiresAt != null

                && !Instant.now().isBefore(paymentExpiresAt);
    }

    public boolean isTerminal() {

        return status == OrderStatus.DELIVERED

                || status == OrderStatus.CANCELLED

                || status == OrderStatus.EXPIRED;
    }
    @Column(
    	    name = "promotion_discount_amount",
    	    nullable = false,
    	    precision = 14,
    	    scale = 2
    	)
    	private BigDecimal promotionDiscountAmount =
    	    new BigDecimal("0.00");

    	@Column(name = "promotion_name", length = 150)
    	private String promotionName;

    	@Column(name = "promotion_code", length = 50)
    	private String promotionCode;
}