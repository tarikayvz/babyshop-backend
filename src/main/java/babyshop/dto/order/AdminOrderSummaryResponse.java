package babyshop.dto.order;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;

public record AdminOrderSummaryResponse(

    Long id,

    String orderNumber,

    Long userId,

    String customerName,

    String customerEmail,

    OrderStatus status,

    PaymentStatus paymentStatus,

    OrderStockStatus stockStatus,

    String currency,

    BigDecimal totalPrice,

    int preparationDays,

    Instant paymentExpiresAt,

    Instant createdAt,

    Instant updatedAt

) {
}