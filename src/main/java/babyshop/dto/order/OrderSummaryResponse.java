package babyshop.dto.order;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;

public record OrderSummaryResponse(

    Long id,

    String orderNumber,

    OrderStatus status,

    PaymentStatus paymentStatus,

    String currency,

    BigDecimal totalPrice,

    int itemCount,

    String primaryImageUrl,

    Instant paymentExpiresAt,

    Instant createdAt

) {
}