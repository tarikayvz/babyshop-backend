package babyshop.dto.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;

public record OrderResponse(

    Long id,

    String orderNumber,

    OrderStatus status,

    PaymentStatus paymentStatus,

    OrderStockStatus stockStatus,

    String currency,

    BigDecimal subtotal,

    BigDecimal discountAmount,

    BigDecimal packagingFee,

    BigDecimal shippingFee,

    BigDecimal totalPrice,

    int itemCount,

    long totalQuantity,

    long totalProductQuantity,

    int preparationDays,

    String customerNote,

    String customerEmail,

    String cancellationReason,

    boolean paymentAllowed,

    boolean cancellationAllowed,

    OrderAddressResponse shippingAddress,

    OrderAddressResponse billingAddress,

    List<OrderItemResponse> items,

    List<OrderStatusHistoryResponse> statusHistory,

    Instant paymentExpiresAt,

    Instant paidAt,

    Instant cancelledAt,

    Instant createdAt,

    Instant updatedAt,

    BigDecimal promotionDiscountAmount,

    String promotionName,

    String promotionCode

) {}